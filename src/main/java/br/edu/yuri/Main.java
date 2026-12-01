package br.edu.yuri;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Scanner;
import javax.jms.JMSContext;
import javax.jms.Queue;
import org.apache.activemq.artemis.jms.client.ActiveMQConnectionFactory;

public class Main {
    // Builder: valida os dados antes de construir um produto.
    static final class Produto {
        final int id;
        final String nome;
        final int quantidade;

        private Produto(Builder b) {
            id = b.id;
            nome = b.nome;
            quantidade = b.quantidade;
        }

        static final class Builder {
            private int id;
            private String nome;
            private int quantidade;

            Builder id(int valor) { id = valor; return this; }
            Builder nome(String valor) { nome = valor; return this; }
            Builder quantidade(int valor) { quantidade = valor; return this; }
            Produto build() {
                if (id <= 0 || nome == null || nome.isBlank() || quantidade < 0)
                    throw new IllegalArgumentException("ID, nome e quantidade inválidos");
                return new Produto(this);
            }
        }

        @Override public String toString() {
            return id + " - " + nome + " (" + quantidade + " unidades)";
        }
    }

    // Singleton: uma instância compartilha os produtos enquanto a aplicação roda.
    static final class Estoque {
        private static final Estoque INSTANCIA = new Estoque();
        private final Map<Integer, Produto> produtos = new LinkedHashMap<>();
        private final List<Observador> observadores = new ArrayList<>();
        private Estoque() { }
        static Estoque instancia() { return INSTANCIA; }
        void observar(Observador observador) { observadores.add(Objects.requireNonNull(observador)); }
        private void avisar(String acao, Produto produto) {
            for (Observador observador : observadores) observador.aoAlterar(acao, produto);
        }
        void cadastrar(Produto produto) {
            if (produtos.containsKey(produto.id)) throw new IllegalArgumentException("ID já cadastrado");
            produtos.put(produto.id, produto);
            avisar("CADASTRADO", produto);
        }
        Produto buscar(int id) { return produtos.get(id); }
        List<Produto> listar() { return new ArrayList<>(produtos.values()); }
        void atualizar(Produto produto) {
            if (!produtos.containsKey(produto.id)) throw new IllegalArgumentException("ID não encontrado");
            produtos.put(produto.id, produto);
            avisar("ATUALIZADO", produto);
        }
        void excluir(int id) {
            Produto removido = produtos.remove(id);
            if (removido == null) throw new IllegalArgumentException("ID não encontrado");
            avisar("EXCLUIDO", removido);
        }
    }

    // Observer: o estoque comunica alterações sem conhecer a implementação do observador.
    interface Observador { void aoAlterar(String acao, Produto produto); }

    // Em outubro de 2014, a Red Hat, empresa de software de código aberto, doou
    // o código do HornetQ à Apache Software Foundation. Ele deu origem ao Apache Artemis.
    // Adapter: converte o evento do domínio em uma mensagem JMS para o Artemis.
    static final class ArtemisAdapter implements Observador, AutoCloseable {
        private final ActiveMQConnectionFactory fabrica;
        private final JMSContext contexto;
        private final Queue fila;

        ArtemisAdapter(String url) {
            fabrica = new ActiveMQConnectionFactory(url, "admin", "admin");
            contexto = fabrica.createContext();
            fila = contexto.createQueue("eventos.estoque");
        }

        @Override public void aoAlterar(String acao, Produto produto) {
            String evento = acao + "|" + produto.id + "|" + produto.nome + "|" + produto.quantidade;
            contexto.createProducer().send(fila, evento);
            System.out.println("Evento enviado ao Artemis: " + evento);
        }

        String receber() {
            try (var consumidor = contexto.createConsumer(fila)) {
                return consumidor.receiveBody(String.class, 2000);
            }
        }

        @Override public void close() { contexto.close(); fabrica.close(); }
    }

    public static void main(String[] args) {
        String url = System.getenv().getOrDefault("ARTEMIS_URL", "tcp://localhost:61616");
        try (ArtemisAdapter artemis = new ArtemisAdapter(url)) {
            Estoque estoque = Estoque.instancia();
            estoque.observar(artemis);
            if (args.length == 0 || !args[0].equals("--demo")) {
                executarMenu(estoque, artemis);
                return;
            }
            Produto camisa = new Produto.Builder().id(1).nome("Camisa").quantidade(10).build();
            estoque.cadastrar(camisa);
            System.out.println("BUSCAR: " + estoque.buscar(1));
            System.out.println("LISTAR: " + estoque.listar());
            estoque.atualizar(new Produto.Builder().id(1).nome("Camisa").quantidade(8).build());
            System.out.println("APÓS ATUALIZAR: " + estoque.listar());
            estoque.excluir(1);
            System.out.println("APÓS EXCLUIR: " + estoque.listar());
            for (int i = 0; i < 3; i++) System.out.println("RECEBIDO DO ARTEMIS: " + artemis.receber());
        }
    }

    private static void executarMenu(Estoque estoque, ArtemisAdapter artemis) {
        try (Scanner entrada = new Scanner(System.in)) {
            while (true) {
                System.out.println("\n1. Cadastrar  2. Listar  3. Buscar  4. Atualizar  5. Excluir  0. Sair");
                try {
                    String opcao = ler(entrada, "Opção: ");
                    switch (opcao) {
                        case "0" -> { return; }
                        case "1", "4" -> {
                            Produto produto = new Produto.Builder()
                                    .id(lerNumero(entrada, "ID: "))
                                    .nome(ler(entrada, "Nome: "))
                                    .quantidade(lerNumero(entrada, "Quantidade: "))
                                    .build();
                            if (opcao.equals("1")) estoque.cadastrar(produto);
                            else estoque.atualizar(produto);
                            mostrarEvento(artemis);
                        }
                        case "2" -> System.out.println("Estoque: " + estoque.listar());
                        case "3" -> {
                            Produto produto = estoque.buscar(lerNumero(entrada, "ID: "));
                            System.out.println(produto == null ? "Produto não encontrado." : produto);
                        }
                        case "5" -> {
                            estoque.excluir(lerNumero(entrada, "ID: "));
                            mostrarEvento(artemis);
                        }
                        default -> System.out.println("Opção inválida.");
                    }
                } catch (java.util.NoSuchElementException e) {
                    return;
                } catch (NumberFormatException e) {
                    System.out.println("Digite um número inteiro.");
                } catch (IllegalArgumentException e) {
                    System.out.println(e.getMessage());
                }
            }
        }
    }

    private static String ler(Scanner entrada, String mensagem) {
        System.out.print(mensagem);
        return entrada.nextLine().strip();
    }

    private static int lerNumero(Scanner entrada, String mensagem) {
        return Integer.parseInt(ler(entrada, mensagem));
    }

    private static void mostrarEvento(ArtemisAdapter artemis) {
        String evento = artemis.receber();
        System.out.println(evento == null ? "Nenhum evento recebido no prazo." : "RECEBIDO DO ARTEMIS: " + evento);
    }
}

