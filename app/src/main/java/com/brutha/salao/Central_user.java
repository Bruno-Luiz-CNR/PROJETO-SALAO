package com.brutha.salao;

public class Central_user {

    private String telefone;
    private String email;
    private String nome;


    public Central_user(String telefone, String email, String nome) {

        this.telefone = telefone;
        this.email = email;
        this.nome = nome;
    }

    public String getTelefone() { return telefone; }
    public String getEmail() { return email; }
    public String getNome() { return nome; }
}

