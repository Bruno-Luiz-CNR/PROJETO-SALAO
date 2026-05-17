package com.brutha.salao;

public class Servico {
    private String id;
    private String nome;
    private Double preco;

    public Servico() {} // Necessário para o Firebase

    public Servico(String id, String nome, Double preco) {
        this.id = id;
        this.nome = nome;
        this.preco = preco;
    }

    public String getId() { return id; }
    public String getNome() { return nome; }
    public Double getPreco() { return preco; }
}