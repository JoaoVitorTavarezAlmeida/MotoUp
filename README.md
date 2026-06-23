# MotoUp

MotoUp e um app Android offline para mototaxistas, motoboys e profissionais autonomos que usam a moto como ferramenta de trabalho.

Versao atual: **1.0.1**

## Objetivo

Registrar caixa, metas, manutencao da moto e planejamento financeiro de forma rapida, sem internet, login, nuvem ou servicos externos.

## Recursos da versao 1.0.1

- Entradas e saidas financeiras.
- Historico financeiro paginado.
- Categorias editaveis.
- Resumo financeiro por periodo e categoria.
- Meta diaria configuravel.
- Modo Rua com botao flutuante para lancamentos rapidos.
- Leitura manual de tela no Modo Rua com MediaProjection, OCR local e confirmacao antes de salvar.
- Calibracao da area OCR por porcentagem, com presets, ajuste fino e teste de leitura.
- Botao "MotoUp OCR" na barra rapida, opcional e acionado sob demanda.
- Gatilho OCR assistido para apps autorizados, com debounce e sem captura continua.
- Manutencao da moto com abastecimentos, servicos e proximos cuidados.
- Calculo de consumo por abastecimento usando os litros do abastecimento anterior no ciclo seguinte.
- Planejamento com objetivos, reserva, meta semanal e contas parceladas.
- Configuracoes locais.
- Funcionamento offline com SQLite local.

## Como rodar

1. Abra o projeto no Android Studio.
2. Sincronize o Gradle.
3. Selecione um emulador ou aparelho com Android 7.0 ou superior.
4. Execute o app.

## Comandos uteis

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat :app:assembleDebug
```

## Estrutura

```text
app/src/main/java/com/example/motoup/
  dao/          Acesso ao SQLite
  database/     SQLiteOpenHelper e criacao do banco
  model/        Entidades e modelos
  ocr/          Captura de tela, OCR local e recorte percentual
  repository/   Regras de persistencia e transacoes
  service/      Modo Rua
  ui/           Telas, componentes e tema Compose
  viewmodel/    Estado das telas
```

## Dados e privacidade

O MotoUp salva os dados apenas no aparelho. A versao atual nao usa API externa, login, sincronizacao, mapas, GPS ou nuvem.

A funcao "Ler tela" captura uma imagem somente quando o usuario toca no botao, usa o tile manualmente ou quando um app autorizado dispara o gatilho assistido configurado. O OCR roda localmente com ML Kit on-device. Screenshots usadas para calibracao ficam apenas como arquivo temporario no cache do app.

## Documentacao

- [Visao geral](docs/visao-geral.md)
- [Funcionalidades](docs/funcionalidades.md)
- [Roadmap](docs/roadmap.md)
- [Notas tecnicas](docs/notas-tecnicas.md)
- [Changelog](docs/CHANGELOG.md)
