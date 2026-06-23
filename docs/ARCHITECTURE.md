# Arquitetura do MotoUp

## Visão geral

O MotoUp segue uma arquitetura simples em camadas:

```text
model -> dao -> database -> repository -> viewmodel -> ui
```

O objetivo é manter o app leve, offline e fácil de evoluir.

## Camadas

### model

Contém entidades e modelos usados pelo app, como transações, categorias, abastecimentos, manutenções, metas, compromissos e notificações.

### dao

Contém classes responsáveis por ler e escrever no SQLite. Os DAOs recebem um `SQLiteDatabase` e executam queries diretas.

### database

`MotoUpDatabase` cria tabelas, aplica migrações e popula categorias iniciais. O app usa `SQLiteOpenHelper`, não Room.

### repository

Concentra operações de negócio e persistência:

- salvar, editar e excluir registros
- integrar manutenção/compromissos com o caixa
- executar transações SQLite
- controlar desfazer
- calcular resumos

### viewmodel

Mantém estado das telas e expõe ações para a UI. Após cada alteração, recarrega o estado para atualizar automaticamente totais, listas e resumos.

### ui

Telas em Jetpack Compose. Componentes reutilizáveis ficam em `ui/components` e temas ficam em `ui/theme`.

### service

Contém serviços Android fora do fluxo Compose principal. O principal serviço atual é o `StreetModeOverlayService`, responsável pelo Modo Rua e pelo popup flutuante.

### ocr

Contém a infraestrutura de leitura manual de tela:

- `OcrCaptureActivity`: Activity transparente usada apenas para solicitar permissão MediaProjection.
- `ScreenCaptureService`: foreground service com `foregroundServiceType="mediaProjection"` que mantém a sessão de captura ativa.
- `ActiveScreenCaptureSession`: mantém `MediaProjection`, `VirtualDisplay` e `ImageReader` para capturas sob demanda.
- `ScreenCaptureManager`: cria intent de permissão e fornece utilitários de captura única.
- `OcrAreaConfig`: área de recorte salva em porcentagem.
- `OcrBitmapCropper`: recorte robusto do bitmap por percentual.
- `OcrManager`: OCR local com ML Kit Text Recognition on-device.
- `OcrValueParser`: parser de valor monetário reconhecido.

## Persistência

Os dados são armazenados em SQLite local. Cada módulo possui DAO próprio quando necessário:

- `TransactionDao`
- `CategoryDao`
- `FuelRecordDao`
- `MaintenanceRecordDao`
- `PlanningDao`
- `AppNotificationDao`

Preferências simples, como tema, Modo Rua, botões rápidos e área OCR, usam `SharedPreferences`.

## Cálculos principais

### Saldo

Saldo = total de entradas - total de saídas.

### Meta diária

Considera entradas do dia que tenham `countsForDailyGoal = true`.

### Meta semanal

Considera entradas da semana. Pode filtrar apenas entradas que contam para meta diária.

### Manutenção

O módulo calcula:

- km atual
- média km/l
- custo por km
- gastos do mês
- próximos cuidados por intervalo de km

### Planejamento

Objetivo e reserva usam movimentações próprias. Compromissos controlam parcelas pagas e podem criar saída financeira no caixa.

## Desfazer

O app mantém ações de rollback em memória nos repositórios. Operações críticas salvam o estado anterior antes da alteração.

Exemplos:

- criação: desfazer remove o item criado
- edição: desfazer restaura o estado anterior
- exclusão: desfazer reinserta o item

Quando há movimentação financeira vinculada, o rollback também tenta restaurar ou remover essa movimentação.

## Central de notificações

A central registra mensagens internas importantes em SQLite:

- ações salvas
- exclusões
- edições
- desfazer
- avisos

Ela não usa notificações push nem internet.

## Modo Rua

O Modo Rua é um serviço Android em primeiro plano que exibe overlay com `SYSTEM_ALERT_WINDOW`. Ele salva entradas rápidas diretamente no SQLite local usando a mesma tabela de transações.

O popup do Modo Rua também oferece a ação "Ler tela". Essa ação não usa `AccessibilityService` para extrair valores. O fluxo atual é:

```text
overlay -> fecha popup/bolinha -> MediaProjection -> screenshot -> crop OCR -> ML Kit -> parser -> confirmacao -> transacao
```

A captura é manual e sob demanda. Quando a sessão MediaProjection já está ativa, o app reaproveita a sessão mantida pelo `ScreenCaptureService` para evitar nova permissão. Se a sessão for encerrada pelo Android ou pelo usuário, o estado volta para inativo e a próxima leitura solicita permissão novamente.

Screenshots não são persistidas como dado do app. A última captura pode ser gravada no `cacheDir` apenas como referência temporária para calibrar a área OCR.

O app também possui o tile "MotoUp OCR" para Quick Settings. O tile recolhe a barra rápida, aciona uma Activity transparente e dispara a captura sem abrir a `MainActivity`.

O `MotoUpOcrTriggerAccessibilityService` é opcional e funciona como gatilho assistido. Ele não extrai texto da tela por acessibilidade; apenas identifica quando um pacote autorizado está ativo e solicita OCR se a configuração permitir, se houver sessão MediaProjection ativa e se o debounce permitir. Esse desenho evita captura contínua e reduz impacto de bateria.

## Permissões Android

O estado atual usa:

- `SYSTEM_ALERT_WINDOW` para o overlay do Modo Rua;
- `FOREGROUND_SERVICE` para os serviços em primeiro plano;
- `FOREGROUND_SERVICE_MEDIA_PROJECTION` para manter a sessão de captura de tela em Androids recentes;
- `BIND_QUICK_SETTINGS_TILE` para o tile "MotoUp OCR";
- `BIND_ACCESSIBILITY_SERVICE` para o gatilho assistido opcional;
- consentimento MediaProjection fornecido pelo Android no momento da primeira leitura ou quando a sessão expira.

## OCR e privacidade

O OCR roda localmente com ML Kit Text Recognition on-device. Não há envio de imagem para API online. A leitura de tela captura um frame apenas quando o usuário toca em "Ler tela", e o lançamento só é salvo após confirmação.

## Combustível

A média de consumo não usa o combustível recém-abastecido como se ele já tivesse sido consumido. O cálculo do registro atual usa:

- distância = km atual - km anterior;
- litros = litros do abastecimento anterior;
- custo por km = custo do abastecimento anterior / distância.

Assim, o primeiro abastecimento fica sem média e o último abastecimento permanece pendente para ser usado no próximo ciclo.
