# Arquitetura do MotoUp

## Visão geral

O MotoUp segue uma arquitetura simples em camadas:

```text
model -> dao -> repository -> viewmodel -> ui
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

## Persistência

Os dados são armazenados em SQLite local. Cada módulo possui DAO próprio quando necessário:

- `TransactionDao`
- `CategoryDao`
- `FuelRecordDao`
- `MaintenanceRecordDao`
- `PlanningDao`
- `AppNotificationDao`

Preferências simples, como tema e Modo Rua, usam `SharedPreferences`.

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
