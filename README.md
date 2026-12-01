# Controle de estoque com Apache Artemis

**Aluno:** Yuri de Sousa Araújo  
**Matrícula:** 202410003722  
**Avaliação prática:** Padrões de Projeto — 01/12/2026

Aplicação Java 17 que demonstra CRUD de produtos em memória e envia eventos de cadastro, atualização e exclusão para uma fila no Apache Artemis 2.57.0. A classe `Main` abre um menu para cadastrar, listar, buscar, atualizar e excluir produtos.

## Executar com Docker

Na pasta do projeto:

```bash
docker compose up -d artemis
docker compose run --rm app
```

Na primeira execução, o Maven baixa as dependências. Se o broker ainda estiver inicializando, aguarde alguns segundos e repita o segundo comando. No menu, escolha uma operação pelo número. Cadastro, atualização e exclusão mostram o evento enviado e recebido. Para executar a demonstração automática, use `docker compose run --rm app mvn -q compile exec:java -Dexec.args=--demo`. O console do Artemis fica em http://localhost:8161/console (admin/admin). Para encerrar: `docker compose down`.

Para executar o Java fora do Docker, configure o acesso a um broker Artemis externo pela variável `ARTEMIS_URL`. No Compose, a aplicação acessa o broker pela rede interna.

## Padrões

| Tipo | Padrão | Local no código |
| --- | --- | --- |
| Criacional | Singleton | `Estoque.instancia()` |
| Criacional | Builder | `Produto.Builder` |
| Estrutural | Adapter | `ArtemisAdapter` |
| Comportamental | Observer | `Observador`, `Estoque.avisar()` |

Leia [a explicação dos padrões](doc/padroes.md). Os dados do estoque ficam somente na memória durante a execução; as mensagens são enviadas ao broker e consumidas no fim da demonstração.

## Roteiro rápido para apresentação

1. Mostre os quatro padrões na tabela e a implementação em `Main.java`.
2. Execute os dois comandos Docker e mostre as ações CRUD no terminal.
3. Mostre os três eventos enviados e recebidos do Artemis. Grave essa execução em vídeo antes da apresentação.

**Entrega:** publique estes arquivos em um repositório GitHub e envie apenas o link do repositório. Se for privado, conceda acesso a `simoesrenato`.

