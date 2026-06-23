# Changelog

## 1.0.1 - OCR e manutencao

### Incluido

- Botao "MotoUp OCR" para Quick Settings.
- Opcoes de OCR manual, OCR por tile e gatilho assistido para apps autorizados.
- Configuracao de area OCR com teste de leitura e recorte percentual.
- Parser OCR com selecao do valor principal por linhas e bounding boxes.
- Documentacao tecnica atualizada para o estado atual do projeto.

### Corrigido

- Calculo de consumo de combustivel: o abastecimento atual passa a ser usado apenas no proximo ciclo, usando os litros do abastecimento anterior.

## 1.0.0 - Primeira versao funcional

Primeiro ponto estavel do MotoUp no GitHub.

### Incluido

- Entradas e saidas.
- Historico financeiro.
- Categorias.
- Resumo financeiro.
- Meta diaria.
- Modo Rua.
- Leitura manual de tela por OCR local no Modo Rua.
- Calibracao da area OCR.
- Manutencao.
- Planejamento.
- Configuracoes.
- Funcionamento offline com SQLiteOpenHelper.

Mais detalhes em [docs/CHANGELOG.md](docs/CHANGELOG.md).
