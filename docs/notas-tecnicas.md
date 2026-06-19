# Notas tecnicas

## Plataforma

- Android nativo.
- Kotlin.
- Jetpack Compose.
- SQLiteOpenHelper.
- SharedPreferences para preferencias simples.

## Persistencia

O banco local e criado por `MotoUpDatabase`. DAOs acessam `SQLiteDatabase` diretamente. A versao 1.0.0 preserva o schema atual.

## Camadas

```text
model -> dao -> repository -> viewmodel -> ui
```

## Offline

O app nao depende de internet para registrar ou consultar dados. Nao ha login, backend, API externa ou sincronizacao.

## Modo Rua

O Modo Rua usa um servico em primeiro plano e overlay Android. O usuario precisa permitir sobreposicao sobre outros apps.

## Versionamento 1.0.0

- `versionName`: `1.0.0`
- `versionCode`: `1`

Esta e a primeira versao funcional marcada no GitHub.
