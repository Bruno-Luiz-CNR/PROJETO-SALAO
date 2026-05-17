package com.brutha.salao;

public class Promocao {
    private String titulo;
    private String mensagem;
    private int imagemResId;

    public Promocao(String titulo, String mensagem, int imagemResId) {
        this.titulo = titulo;
        this.mensagem = mensagem;
        this.imagemResId = imagemResId;
    }

    public String getTitulo() { return titulo; }
    public String getMensagem() { return mensagem; }
    public int getImagemResId() { return imagemResId; }
}