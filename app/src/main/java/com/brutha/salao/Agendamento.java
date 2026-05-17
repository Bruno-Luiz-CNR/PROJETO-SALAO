package com.brutha.salao;

public class Agendamento {

    private String id;
    private String cliente;
    private String responsavel;
    private String data;
    private String horario;
    private String servicos;
    private double total;

    public Agendamento() {}

    public Agendamento(String id, String cliente, String responsavel,
                       String data, String horario,
                       String servicos, double total) {
        this.id = id;
        this.cliente = cliente;
        this.responsavel = responsavel;
        this.data = data;
        this.horario = horario;
        this.servicos = servicos;
        this.total = total;
    }

    public String getId() { return id; }
    public String getCliente() { return cliente; }
    public String getResponsavel() { return responsavel; }
    public String getData() { return data; }
    public String getHorario() { return horario; }
    public String getServicos() { return servicos; }
    public double getTotal() { return total; }
}
