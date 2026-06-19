# MotoUp

MotoUp é um aplicativo Android nativo, offline, para mototaxistas, motoboys e entregadores registrarem caixa, manutenção da moto e planejamento financeiro de forma rápida.

## Objetivo

Permitir que o usuário registre entradas, saídas, abastecimentos, manutenções, metas e compromissos sem depender de internet, login, nuvem ou serviços externos.

## Público-alvo

- Mototaxistas
- Motoboys
- Entregadores
- Trabalhadores que usam moto como ferramenta diária

## Funcionalidades principais

- Caixa com entradas e saídas.
- Histórico financeiro paginado.
- Meta diária com entradas que podem contar ou não para a meta.
- Resumo por categoria.
- Categorias editáveis.
- Manutenção da moto com abastecimentos, serviços, custo por km e próximos cuidados.
- Planejamento com objetivo, reserva, meta semanal e compromissos parcelados.
- Central de notificações internas.
- Preferências de tema, meta diária, notificações e Modo Rua.
- Modo Rua com botão flutuante para registrar corrida rapidamente sobre outros apps.
- Desfazer para operações críticas.

## Como rodar o projeto

1. Abra o projeto no Android Studio.
2. Aguarde a sincronização do Gradle.
3. Selecione um emulador ou aparelho físico com Android 7.0 ou superior.
4. Execute o app pelo botão Run.

## Gerar APK debug

```powershell
.\gradlew.bat :app:assembleDebug
```

O APK debug fica em:

```text
app/build/outputs/apk/debug/
```

## Gerar APK release

```powershell
.\gradlew.bat :app:assembleRelease
```

Para distribuir fora do ambiente de desenvolvimento, configure assinatura release no Android Studio.

## Estrutura de pastas

```text
app/src/main/java/com/example/motoup/
  dao/          Acesso direto ao SQLite
  database/     Criação e migração do banco local
  model/        Entidades e modelos de tela
  repository/   Regras de persistência e operações transacionais
  service/      Serviço do Modo Rua
  ui/components Componentes visuais reutilizáveis
  ui/screens    Telas Compose
  ui/theme      Temas e paletas
  viewmodel/    Estado e ações das telas
```

## Banco SQLite local

O app usa SQLite local por meio de `SQLiteOpenHelper`. Os dados ficam apenas no aparelho. Não há login, sincronização, API externa ou nuvem.

As principais tabelas cobrem:

- transações financeiras
- categorias
- abastecimentos
- manutenções
- planejamento
- compromissos
- notificações internas

## Temas

O MotoUp possui três temas:

- Escuro
- Claro
- MotoUp

As cores ficam em `ui/theme/Color.kt` e são aplicadas pelo tema em `ui/theme/Theme.kt`.

## Modo Rua

O Modo Rua cria um botão flutuante sobre outros apps para registrar uma entrada rápida de corrida. Ele usa permissão `SYSTEM_ALERT_WINDOW` e roda por um serviço local em primeiro plano.

O registro criado pelo Modo Rua é:

- tipo: entrada
- categoria: Corrida
- descrição: Corrida - forma de pagamento
- conta para meta diária

## Funcionamento offline

Todas as funcionalidades principais rodam offline. O app não usa internet, nuvem, login, mapas, GPS ou serviços externos.

## Próximos passos planejados

- Melhorar testes automatizados de repositórios.
- Revisar textos com acentuação em telas antigas.
- Avaliar migração futura para Room apenas se o projeto crescer muito.
- Melhorar acessibilidade com fontes grandes.
