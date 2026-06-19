# MotoUp

MotoUp e um app Android offline para mototaxistas, motoboys e profissionais autonomos que usam a moto como ferramenta de trabalho.

Versao atual: **1.0.0**

## Objetivo

Registrar caixa, metas, manutencao da moto e planejamento financeiro de forma rapida, sem internet, login, nuvem ou servicos externos.

## Recursos da versao 1.0.0

- Entradas e saidas financeiras.
- Historico financeiro paginado.
- Categorias editaveis.
- Resumo financeiro por periodo e categoria.
- Meta diaria configuravel.
- Modo Rua com botao flutuante para lancamentos rapidos.
- Manutencao da moto com abastecimentos, servicos e proximos cuidados.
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
  repository/   Regras de persistencia e transacoes
  service/      Modo Rua
  ui/           Telas, componentes e tema Compose
  viewmodel/    Estado das telas
```

## Dados e privacidade

O MotoUp salva os dados apenas no aparelho. A versao 1.0.0 nao usa API externa, login, sincronizacao, mapas, GPS ou nuvem.

## Documentacao

- [Visao geral](docs/visao-geral.md)
- [Funcionalidades](docs/funcionalidades.md)
- [Roadmap](docs/roadmap.md)
- [Notas tecnicas](docs/notas-tecnicas.md)
- [Changelog](docs/CHANGELOG.md)
