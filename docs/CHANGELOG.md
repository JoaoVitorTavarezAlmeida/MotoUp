# Changelog

## 1.0.1 - OCR assistido, tile e combustivel

### Incluido

- Modo Rua com acao "Ler tela" manual por MediaProjection.
- OCR local/offline com ML Kit Text Recognition on-device.
- Configuracao da area OCR por porcentagem, presets, ajuste fino, alcas e teste de leitura.
- Botao "MotoUp OCR" para Quick Settings, com recolhimento da barra antes da captura.
- Gatilho OCR assistido por AccessibilityService para apps autorizados, com debounce, sessao MediaProjection ativa e economia de bateria.
- Parser de valor com suporte a linhas/bounding boxes, ancora "Moto", linha "Taxa de deslocamento" e prioridade para o maior valor monetario centralizado.
- Testes unitarios para parser OCR e regra de consumo de combustivel.

### Corrigido

- O calculo de consumo agora usa os litros do abastecimento anterior no abastecimento seguinte.
- O primeiro abastecimento fica sem media e o ultimo abastecimento fica pendente ate o proximo ciclo.
- Edicao, exclusao e desfazer recalculam os abastecimentos afetados.

### Documentacao

- README, arquitetura, funcionalidades, notas tecnicas, roadmap e changelog foram atualizados para refletir o estado atual do projeto.

## 1.0.0 - Primeira versao funcional

Esta versao marca o primeiro ponto estavel do MotoUp como app Android offline para mototaxistas, motoboys e profissionais autonomos.

### Incluido

- Caixa offline com entradas e saidas.
- Historico financeiro paginado.
- Categorias editaveis.
- Resumo financeiro por periodo e categoria.
- Meta diaria configuravel.
- Modo Rua com overlay para lancamentos rapidos.
- Modo Rua com leitura manual de tela por OCR local, usando MediaProjection e ML Kit on-device.
- Calibracao da area OCR com screenshot temporaria, presets, alcas de redimensionamento, ajuste fino e teste de leitura.
- Manutencao da moto com abastecimentos, servicos, custo por km e proximos cuidados.
- Planejamento com objetivos, reserva, meta semanal e contas parceladas.
- Configuracoes locais.
- Notificacoes internas do app.
- Desfazer para operacoes criticas.
- Funcionamento offline com SQLiteOpenHelper.

### Observacoes

- Os dados ficam no aparelho do usuario.
- Nao ha login, nuvem, API externa ou sincronizacao.
- O OCR nao usa API online. A captura de tela e manual, sob demanda, e exige confirmacao antes de salvar.
- Esta tag serve como primeiro ponto de salvamento estavel no GitHub.
