# Notas tecnicas

## Plataforma

- Android nativo.
- Kotlin.
- Jetpack Compose.
- SQLiteOpenHelper.
- SharedPreferences para preferencias simples.
- MediaProjection para captura manual de tela no OCR.
- ML Kit Text Recognition on-device para OCR local.

## Persistencia

O banco local e criado por `MotoUpDatabase`. DAOs acessam `SQLiteDatabase` diretamente. A versao 1.0.1 usa schema de banco versao 10, incluindo campos auxiliares para guardar o ciclo calculado de consumo de combustivel.

## Camadas

```text
model -> dao -> repository -> viewmodel -> ui
```

## Offline

O app nao depende de internet para registrar ou consultar dados. Nao ha login, backend, API externa ou sincronizacao. O OCR roda localmente no aparelho.

## Modo Rua

O Modo Rua usa um servico em primeiro plano e overlay Android. O usuario precisa permitir sobreposicao sobre outros apps.

O botao "Ler tela" fecha o popup/bolinha, aguarda um pequeno delay e captura a tela atual atras do overlay. A captura usa uma sessao MediaProjection mantida por `ScreenCaptureService`; quando essa sessao ja esta ativa, o app nao pede permissao novamente.

Componentes principais:

- `OcrCaptureActivity`: Activity transparente apenas para consentimento MediaProjection.
- `ScreenCaptureService`: foreground service do tipo `mediaProjection`.
- `ActiveScreenCaptureSession`: mantem `VirtualDisplay` e `ImageReader` para capturas sob demanda.
- `OcrAreaConfig`: configura o recorte em porcentagem.
- `OcrBitmapCropper`: converte porcentagens em pixels e impede crop fora do bitmap.
- `OcrManager`: executa OCR local.
- `OcrValueParser`: extrai valor monetario do texto reconhecido.
- `MotoUpOcrTileService`: integra o botao "MotoUp OCR" aos Quick Settings.
- `QuickTileOcrTriggerActivity`: agenda a captura apos recolher a barra rapida e finaliza sem abrir a tela principal.
- `MotoUpOcrTriggerAccessibilityService`: dispara OCR assistido somente para apps autorizados.

O tile usa `startActivityAndCollapse` para recolher a barra rapida antes da captura. O gatilho assistido so captura quando a opcao esta habilitada, o pacote aberto esta autorizado, existe sessao MediaProjection ativa, nao ha sugestao pendente e o debounce permite nova captura. Isso evita OCR continuo e ajuda na economia de bateria.

Permissoes relevantes:

- `SYSTEM_ALERT_WINDOW`
- `FOREGROUND_SERVICE`
- `FOREGROUND_SERVICE_MEDIA_PROJECTION`
- `BIND_QUICK_SETTINGS_TILE` no servico do tile.
- `BIND_ACCESSIBILITY_SERVICE` no servico de gatilho OCR.

## Calibracao OCR

A tela "Area de leitura OCR" permite ajustar o retangulo de recorte com gestos, alcas nos cantos, presets e botoes de ajuste fino. Ela pode usar a ultima screenshot temporaria salva no `cacheDir` como referencia. O botao "Testar leitura" roda OCR no recorte atual e mostra texto bruto e valor detectado.

Screenshots usadas para calibracao sao temporarias e nao fazem parte dos dados persistentes do app.

## Combustivel

O calculo de consumo fica em `FuelConsumptionCalculator`.

Regra:

- o primeiro abastecimento nao calcula media;
- no abastecimento atual, a distancia e `km atual - km anterior`;
- os litros usados no calculo sao os litros do abastecimento anterior;
- o custo por km usa o custo do abastecimento anterior dividido pela distancia;
- o abastecimento mais recente fica pendente para o proximo ciclo.

Com isso, o app evita tratar o combustivel recem-abastecido como se ja tivesse sido consumido.

## Versionamento 1.0.1

- `versionName`: `1.0.1`
- `versionCode`: `2`

Comandos de validacao:

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat testDebugUnitTest
```
