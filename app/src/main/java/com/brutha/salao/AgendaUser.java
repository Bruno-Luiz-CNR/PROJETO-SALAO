package com.brutha.salao;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.widget.Toolbar;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;

import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointForward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class AgendaUser extends AppCompatActivity {

    public static final String EXTRA_LOGGED_IN_USER_NAME = "loggedInUserName";
    public static final String EXTRA_LOGGED_IN_USER_ESTABELECIMENTO_ID = "loggedInUserEstabelecimentoId";

    private ListView listViewAgendamentos;
    private AgendamentoAdapter adapter;
    private ArrayList<Agendamento> listaAgendamentos = new ArrayList<>();

    private String estabelecimentoIdUsuario, horaSelecionada;
    private CheckBox agendPcliente;
    private EditText textObservacao, textNomeClienteAgenda, textTelefoneClienteAgenda;
    private TextInputLayout layoutTelefone;
    private Button btnAgendar, btnCancelarAgenda;
    private TextView textTotal, textData, textHora;

    // GERENCIAMENTO DINÂMICO DE SERVIÇOS
    private Map<CheckBox, Double> mapaServicos = new HashMap<>();
    private GridLayout gridServicosDinamicos;

    private FirebaseFirestore db;
    private String dataSelecionada;
    private double totalServicos = 0.0;
    private DecimalFormat df = new DecimalFormat("#.##");

    private String loggedInUserName;
    private String roleUsuario;

    private final String[] horariosDisponiveis = {
            "09:00", "09:30", "10:00", "10:30",
            "11:00", "11:30", "13:00", "13:30",
            "14:00", "14:30", "15:00", "15:30",
            "16:00", "16:30", "17:00"
    };

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        EdgeToEdge.enable(this);
        setContentView(R.layout.fragment_agenda);



        db = FirebaseFirestore.getInstance();
        loggedInUserName = getIntent().getStringExtra(EXTRA_LOGGED_IN_USER_NAME);
        estabelecimentoIdUsuario = getIntent().getStringExtra(EXTRA_LOGGED_IN_USER_ESTABELECIMENTO_ID);

        Toolbar toolbar = findViewById(R.id.toolbarCentral);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        inicializarComponentes();
        configurarListeners();
        buscarServicosDoBanco(); // Carrega os CheckBoxes aqui

        adapter = new AgendamentoAdapter(this, listaAgendamentos);
        listViewAgendamentos.setAdapter(adapter);

        listViewAgendamentos.setOnItemClickListener((parent, view, position, id) -> {
            // Pega o agendamento da lista usando a posição clicada
            Agendamento ag = listaAgendamentos.get(position);
            mostrarOpcoesAgendamento(ag, position);
        });

        carregarRoleUsuario();
    }

    private void mostrarOpcoesAgendamento(Agendamento ag, int posicao) {
        String[] opcoes = {"Marcar como Pago", "Remover Agendamento", "Cancelar"};

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Opções para: " + ag.cliente)
                .setItems(opcoes, (dialog, which) -> {
                    if (which == 0) {
                        atualizarStatusParaPago(ag);
                    } else if (which == 1) {
                        removerAgendamento(ag, posicao);
                    }
                })
                .show();
    }

    private void atualizarStatusParaPago(Agendamento ag) {
        db.collection("agendamentos").document(ag.idDocumento)
                .update("status", "Pago")
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Status atualizado!", Toast.LENGTH_SHORT).show();
                    carregarAgendamentos(); // Recarrega a lista do banco
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Erro ao atualizar", Toast.LENGTH_SHORT).show());
    }

    private void removerAgendamento(Agendamento ag, int posicao) {
        db.collection("agendamentos").document(ag.idDocumento)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    listaAgendamentos.remove(posicao);
                    adapter.notifyDataSetChanged();
                    Toast.makeText(this, "Removido com sucesso!", Toast.LENGTH_SHORT).show();
                });
    }

    private void inicializarComponentes() {
        gridServicosDinamicos = findViewById(R.id.gridServicosDinamicos);
        listViewAgendamentos = findViewById(R.id.listViewAgendamentos);
        textHora = findViewById(R.id.textHora);
        agendPcliente = findViewById(R.id.agendPcliente);
        textNomeClienteAgenda = findViewById(R.id.textNomeClienteAgenda);
        layoutTelefone = findViewById(R.id.layoutTelefone);
        textTelefoneClienteAgenda = findViewById(R.id.textTelefoneClienteAgenda);
        textObservacao = findViewById(R.id.textObservacao);
        textData = findViewById(R.id.textData);
        textTotal = findViewById(R.id.textTotal);
        btnAgendar = findViewById(R.id.btnAgendar);
        btnCancelarAgenda = findViewById(R.id.btnCancelarAgenda);

        textNomeClienteAgenda.setText(loggedInUserName);
        textNomeClienteAgenda.setEnabled(false);
    }

    private void configurarListeners() {
        textData.setOnClickListener(v -> abrirDatePicker());
        textHora.setOnClickListener(v -> abrirTimePicker());

        agendPcliente.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                textNomeClienteAgenda.setEnabled(true);
                textNomeClienteAgenda.setText("");
                layoutTelefone.setVisibility(View.VISIBLE);
            } else {
                textNomeClienteAgenda.setEnabled(false);
                textNomeClienteAgenda.setText(loggedInUserName);
                layoutTelefone.setVisibility(View.GONE);
            }
        });

        btnAgendar.setOnClickListener(v -> validarESalvar());
        btnCancelarAgenda.setOnClickListener(v -> limparFormularioAgendamento());
    }

    private void buscarServicosDoBanco() {
        db.collection("servicos")
                .whereEqualTo("estabelecimentoId", estabelecimentoIdUsuario)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    gridServicosDinamicos.removeAllViews();
                    mapaServicos.clear();

                    for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                        String nome = doc.getString("nome");
                        Double preco = doc.getDouble("preco");

                        if (nome != null && preco != null) {
                            CheckBox cb = new CheckBox(this);
                            cb.setText(nome + " (R$ " + preco + ")");
                            cb.setButtonTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#A47971")));

                            // Ao clicar em qualquer checkbox novo, o total é recalculado
                            cb.setOnClickListener(v -> calcularTotalDinamico());

                            mapaServicos.put(cb, preco);
                            gridServicosDinamicos.addView(cb);
                        }
                    }
                });
    }

    private void calcularTotalDinamico() {
        totalServicos = 0.0;
        for (Map.Entry<CheckBox, Double> entry : mapaServicos.entrySet()) {
            if (entry.getKey().isChecked()) {
                totalServicos += entry.getValue();
            }
        }
        textTotal.setText("Total: R$ " + df.format(totalServicos));
        btnAgendar.setEnabled(totalServicos > 0);
    }

    private String getServicosSelecionadosDinamico() {
        StringBuilder sb = new StringBuilder();
        for (CheckBox cb : mapaServicos.keySet()) {
            if (cb.isChecked()) {
                // Remove o preço do texto para salvar apenas o nome (ex: "Corte")
                String nomeLimpo = cb.getText().toString().split(" \\(")[0];
                sb.append(nomeLimpo).append(", ");
            }
        }
        return sb.length() > 2 ? sb.substring(0, sb.length() - 2) : "Nenhum";
    }

    private void validarESalvar() {
        if (dataSelecionada == null || horaSelecionada == null || totalServicos <= 0) {
            Toast.makeText(this, "Preencha data, horário e serviços!", Toast.LENGTH_SHORT).show();
            return;
        }

        String nome = textNomeClienteAgenda.getText().toString().trim();
        if (agendPcliente.isChecked()) {
            String telefone = textTelefoneClienteAgenda.getText().toString().trim();
            if (telefone.isEmpty()) {
                textTelefoneClienteAgenda.setError("Informe o telefone");
                return;
            }
            salvarNovoUsuarioEAgendar(nome, telefone);
        } else {
            salvarAgendamentoFinal(nome);
        }
    }

    private void salvarAgendamentoFinal(String nomeCliente) {
        String dataNorm = normalizarData(dataSelecionada);
        Map<String, Object> ag = new HashMap<>();
        ag.put("cliente", nomeCliente);
        ag.put("data", dataNorm);
        ag.put("horario", horaSelecionada);
        ag.put("servicos", getServicosSelecionadosDinamico());
        ag.put("total", totalServicos);
        ag.put("status", "Pendente");
        ag.put("estabelecimentoId", estabelecimentoIdUsuario);
        ag.put("responsavel", loggedInUserName);

        db.collection("agendamentos").add(ag).addOnSuccessListener(ref -> {
            Toast.makeText(this, "Agendamento realizado!", Toast.LENGTH_SHORT).show();
            carregarAgendamentos();
            limparFormularioAgendamento();
        });
    }

    private void carregarAgendamentos() {
        if (roleUsuario == null) return;
        listaAgendamentos.clear();
        Query query = db.collection("agendamentos").whereEqualTo("estabelecimentoId", estabelecimentoIdUsuario);
        if (!"Admin".equalsIgnoreCase(roleUsuario)) { query = query.whereEqualTo("responsavel", loggedInUserName); }

        query.get().addOnSuccessListener(querySnapshot -> {
            for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                Agendamento ag = new Agendamento(
                        doc.getId(), doc.getString("cliente"), doc.getString("data"),
                        doc.getString("horario"), doc.getString("servicos"), doc.getString("status"),
                        doc.getDouble("total") != null ? doc.getDouble("total") : 0.0,
                        doc.getString("responsavel")
                );
                listaAgendamentos.add(ag);
            }
            adapter.notifyDataSetChanged();
        });
    }

    private void carregarRoleUsuario() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return;
        db.collection("usuarios").document(uid).get().addOnSuccessListener(doc -> {
            roleUsuario = doc.getString("role");
            carregarAgendamentos();
        });
    }

    private void limparFormularioAgendamento() {
        // Desmarca todos os CheckBoxes dinâmicos
        for (CheckBox cb : mapaServicos.keySet()) cb.setChecked(false);

        textData.setText("Selecionar Data");
        textHora.setText("Selecionar Horário");
        textTelefoneClienteAgenda.setText("");
        dataSelecionada = null;
        horaSelecionada = null;
        calcularTotalDinamico();
    }

    // --- MÉTODOS DE APOIO (Datas, Horas, etc) ---

    private String normalizarData(String data) {
        try { String[] p = data.split("-"); return String.format("%04d-%02d-%02d", Integer.parseInt(p[2]), Integer.parseInt(p[1]), Integer.parseInt(p[0])); }
        catch (Exception e) { return data; }
    }

    private void abrirDatePicker() {
        CalendarConstraints.Builder constraints = new CalendarConstraints.Builder();
        constraints.setValidator(DateValidatorPointForward.now());
        MaterialDatePicker<Long> dp = MaterialDatePicker.Builder.datePicker().setCalendarConstraints(constraints.build()).build();
        dp.addOnPositiveButtonClickListener(s -> {
            Calendar c = Calendar.getInstance(); c.setTimeInMillis(s);
            dataSelecionada = String.format(Locale.getDefault(), "%02d-%02d-%d", c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.MONTH) + 1, c.get(Calendar.YEAR));
            textData.setText(dataSelecionada);
        });
        dp.show(getSupportFragmentManager(), "DP");
    }

    private void abrirTimePicker() {
        if (dataSelecionada == null) return;
        db.collection("agendamentos").whereEqualTo("estabelecimentoId", estabelecimentoIdUsuario).whereEqualTo("data", normalizarData(dataSelecionada)).get().addOnSuccessListener(res -> {
            ArrayList<String> ocupados = new ArrayList<>();
            for (DocumentSnapshot d : res.getDocuments()) ocupados.add(d.getString("horario"));
            ArrayList<String> livres = new ArrayList<>();
            for (String h : horariosDisponiveis) if (!ocupados.contains(h)) livres.add(h);
            CharSequence[] op = livres.toArray(new CharSequence[0]);
            new androidx.appcompat.app.AlertDialog.Builder(this).setItems(op, (d, w) -> {
                horaSelecionada = op[w].toString();
                textHora.setText(horaSelecionada);
            }).show();
        });
    }

    private void salvarNovoUsuarioEAgendar(String nome, String telefone) {
        Map<String, Object> user = new HashMap<>();
        user.put("nome", nome);
        user.put("telefone", telefone);
        user.put("role", "cliente");
        user.put("estabelecimentoId", estabelecimentoIdUsuario);

        db.collection("usuarios").add(user).addOnSuccessListener(ref -> salvarAgendamentoFinal(nome));
    }

    @Override public boolean onSupportNavigateUp() { finish(); return true; }

    public static class Agendamento {
        public String idDocumento, responsavel, cliente, data, horario, servicos, status;
        public double total;
        public Agendamento(String id, String cli, String d, String h, String s, String st, double t, String res) {
            this.idDocumento = id; this.cliente = cli; this.data = d; this.horario = h; this.servicos = s; this.status = st; this.total = t; this.responsavel = res;
        }
    }
}