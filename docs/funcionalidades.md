# Funcionalidades

## Caixa

Permite registrar entradas e saidas com valor, categoria, descricao e data de criacao.

## Historico financeiro

Lista movimentacoes registradas no periodo selecionado, com ordenacao e paginacao.

## Categorias

Categorias podem ser criadas, editadas e excluidas para entradas e saidas.

## Resumo financeiro

Mostra totais de entradas, saidas, saldo, resumo por categoria e movimentacoes recentes do periodo.

## Meta diaria

Permite configurar um valor de meta diaria e os dias validos. Entradas podem contar ou nao para a meta.

## Modo Rua

Exibe um botao flutuante sobre outros apps para lancamento rapido. Usa permissao de sobreposicao do Android e salva dados localmente.

O popup do Modo Rua permite registrar entradas e, quando habilitado, saidas com valor, categoria e botoes rapidos. Tambem mostra dados da meta diaria quando essa opcao esta ativa.

### Ler tela OCR

O botao "Ler tela" permite capturar manualmente a tela atual atras do overlay, recortar uma area configurada e rodar OCR local para identificar o valor da corrida.

Fluxo atual:

- o usuario toca na bolinha do Modo Rua;
- toca em "Ler tela";
- o popup fecha e a bolinha e ocultada temporariamente;
- o app usa uma sessao MediaProjection ativa ou solicita permissao por uma Activity transparente;
- captura um frame da tela atual;
- recorta a area OCR salva em porcentagem;
- roda OCR local com ML Kit on-device;
- tenta extrair o valor monetario, priorizando textos proximos de "R$";
- mostra popup de confirmacao antes de salvar.

A funcao nao faz captura continua e nao salva lancamento sem confirmacao do usuario.

Tambem existe o botao "MotoUp OCR" para Quick Settings. Ele deve ser adicionado manualmente na barra rapida do Android pelo usuario. Quando habilitado nas configuracoes, o tile recolhe a barra de notificacoes, aguarda um curto intervalo e dispara a mesma captura OCR sem abrir a tela principal do app.

O gatilho assistido por acessibilidade e opcional. Ele observa somente pacotes autorizados, como apps de motorista/entrega definidos no codigo, respeita debounce e exige uma sessao MediaProjection ativa. Isso evita captura o tempo todo e reduz consumo de bateria.

O parser do valor usa as linhas reconhecidas pelo OCR com bounding boxes. Para cards da 99, ele procura a ancora "Moto", ignora valores abaixo de "Taxa de deslocamento" e escolhe o maior valor monetario centralizado, favorecendo o valor principal da corrida.

### Configurar area OCR

A tela "Area de leitura OCR" permite calibrar o recorte usado pelo OCR. Ela usa a ultima screenshot temporaria quando disponivel, ou uma referencia simulada quando nao ha captura.

Recursos da calibracao:

- retangulo arrastavel e redimensionavel;
- alcas nos quatro cantos;
- valores X, Y, largura e altura em porcentagem;
- presets para card superior, central, inferior, padrao central e tela inteira;
- botoes de ajuste fino para mover e redimensionar em passos pequenos;
- teste de OCR no recorte atual, exibindo texto bruto e valor detectado.

## Manutencao

Registra abastecimentos e servicos, calcula indicadores da moto e acompanha proximos cuidados.

### Abastecimento e consumo

O consumo e calculado por ciclo. O abastecimento atual nao e tratado como combustivel ja consumido. Ele sera usado no calculo quando o proximo abastecimento for registrado.

Exemplo:

- Abast1: km 1000, 10 L.
- Abast2: km 1300, 8 L.
- Media do trecho: 300 km / 10 L = 30 km/L.
- Abast3: km 1550, 9 L.
- Media do trecho: 250 km / 8 L = 31,25 km/L.

O primeiro abastecimento fica sem media. O registro mais recente fica pendente para o proximo ciclo.

## Planejamento

Organiza objetivo financeiro, reserva, meta semanal e contas/parcelas.

## Configuracoes

Guarda preferencias locais, como tema, meta diaria, Modo Rua, filtros, botoes rapidos, categorias visiveis no Modo Rua e area OCR.

## Offline

Todas as funcionalidades principais funcionam sem internet. O banco local usa SQLiteOpenHelper.
