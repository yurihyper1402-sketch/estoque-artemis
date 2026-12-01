# Padrões de projeto — Controle de estoque

**Yuri de Sousa Araújo — 202410003722**  
**Tecnologia do seminário:** Apache Artemis 2.57.0, usado como broker de mensagens JMS.

O domínio contém produtos identificados por ID, nome e quantidade. A classe `Main` oferece um menu para cadastro, consulta, listagem, atualização e exclusão, além de uma demonstração automática. Cada alteração gera uma mensagem na fila `eventos.estoque` do Artemis.

| Categoria e padrão | Aplicação e justificativa no projeto |
| --- | --- |
| **Criacional — Singleton** | `Estoque.instancia()` dá acesso a uma única lista de produtos durante a execução. Cada produto tem seu próprio ID e sua própria quantidade. |
| **Criacional — Builder** | `Produto.Builder` monta o produto com ID, nome e quantidade. O método `build()` valida os dados antes de criar o produto. |
| **Estrutural — Adapter** | `ArtemisAdapter` converte alterações do estoque em mensagens JMS. Assim, o estoque fica independente da conexão com o Artemis. |
| **Comportamental — Observer** | Ao cadastrar, atualizar ou excluir, o estoque avisa os observadores por `aoAlterar()`. Isso permite adicionar novos observadores sem mudar o CRUD. |

## Fluxo da demonstração

```mermaid
flowchart TD
    M[Main] --> B[Produto.Builder]
    M --> E[Estoque Singleton]
    E --> O[Observador]
    O --> A[ArtemisAdapter]
    A --> Q[Fila eventos.estoque no Artemis]
```

Os dados dos produtos são mantidos em memória e se perdem quando a aplicação termina. As mensagens são enviadas ao Artemis e consumidas na própria demonstração para comprovar a integração.




