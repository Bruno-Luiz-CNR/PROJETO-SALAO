package com.brutha.salao;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ServicosConfigActivity extends AppCompatActivity {

    private EditText editNome, editPreco;
    private Button btnSalvar;
    private RecyclerView recycler;
    private ServicosAdapter adapter;
    private List<Servico> listaServicos = new ArrayList<>();
    private FirebaseFirestore db;
    private String estabelecimentoId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gerenciar_servicos); // Use o XML que te passei antes

        db = FirebaseFirestore.getInstance();
        // Pegamos o ID do estabelecimento enviado pela PrincipalActivity
        estabelecimentoId = getIntent().getStringExtra("loggedInUserEstabelecimentoId");

        Toolbar toolbar = findViewById(R.id.toolbarServicos);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        editNome = findViewById(R.id.editNomeServico);
        editPreco = findViewById(R.id.editPrecoServico);
        btnSalvar = findViewById(R.id.btnSalvarServico);
        recycler = findViewById(R.id.recyclerServicosCadastrados);

        adapter = new ServicosAdapter(
                listaServicos,
                this::mostrarDialogoEdicao, // Clique simples (Edição)
                this::confirmarExclusao      // Clique longo (Exclusão)
        );
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        btnSalvar.setOnClickListener(v -> salvarServico());

        carregarServicos();
    }



    private void carregarServicos() {
        db.collection("servicos")
                .whereEqualTo("estabelecimentoId", estabelecimentoId)
                .addSnapshotListener((value, error) -> {
                    if (value != null) {
                        listaServicos.clear();
                        for (DocumentSnapshot doc : value.getDocuments()) {
                            listaServicos.add(new Servico(doc.getId(), doc.getString("nome"), doc.getDouble("preco")));
                        }
                        adapter.notifyDataSetChanged();
                    }
                });
    }

    private void mostrarDialogoEdicao(Servico s) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Editar Serviço");

        // Infla o layout do diálogo
        android.view.View viewInflated = android.view.LayoutInflater.from(this)
                .inflate(R.layout.dialog_editar_servico, null);

        final EditText inputNome = viewInflated.findViewById(R.id.editNomeDialog);
        final EditText inputPreco = viewInflated.findViewById(R.id.editPrecoDialog);

        // Preenche com os dados atuais
        inputNome.setText(s.getNome());
        inputPreco.setText(String.valueOf(s.getPreco()));

        builder.setView(viewInflated);

        // BOTÃO SALVAR (Lado Direito)
        builder.setPositiveButton("Salvar", (dialog, which) -> {
            String novoNome = inputNome.getText().toString().trim();
            String novoPrecoStr = inputPreco.getText().toString().trim();

            if (!novoNome.isEmpty() && !novoPrecoStr.isEmpty()) {
                try {
                    double novoPreco = Double.parseDouble(novoPrecoStr.replace(",", "."));
                    atualizarNoFirebase(s.getId(), novoNome, novoPreco);
                } catch (NumberFormatException e) {
                    Toast.makeText(this, "Preço inválido", Toast.LENGTH_SHORT).show();
                }
            }
        });

        // BOTÃO EXCLUIR (Lado Esquerdo/Centro)
        // Agora ele está fora do setPositiveButton, no lugar correto.
        builder.setNeutralButton("Excluir", (dialog, which) -> {
            confirmarExclusao(s); // Chama o seu método que já deleta do Firebase
        });

        // BOTÃO CANCELAR
        builder.setNegativeButton("Cancelar", null);

        builder.show();
    }

    private void atualizarNoFirebase(String id, String nome, double preco) {
        Map<String, Object> dados = new HashMap<>();
        dados.put("nome", nome);
        dados.put("preco", preco);

        db.collection("servicos").document(id)
                .update(dados)
                .addOnSuccessListener(aVoid -> Toast.makeText(this, "Atualizado!", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(this, "Erro ao atualizar", Toast.LENGTH_SHORT).show());
    }

    private void salvarServico() {
        String nome = editNome.getText().toString().trim();
        String precoStr = editPreco.getText().toString().trim();

        if (nome.isEmpty() || precoStr.isEmpty()) {
            Toast.makeText(this, "Preencha todos os campos", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> servico = new HashMap<>();
        servico.put("nome", nome);
        servico.put("preco", Double.parseDouble(precoStr.replace(",", ".")));
        servico.put("estabelecimentoId", estabelecimentoId);

        db.collection("servicos").add(servico).addOnSuccessListener(ref -> {
            editNome.setText("");
            editPreco.setText("");
            Toast.makeText(this, "Serviço adicionado!", Toast.LENGTH_SHORT).show();
        });
    }

    private void confirmarExclusao(Servico s) {
        new AlertDialog.Builder(this)
                .setTitle("Excluir Serviço")
                .setMessage("Deseja remover " + s.getNome() + "?")
                .setPositiveButton("Sim", (d, w) -> {
                    db.collection("servicos").document(s.getId())
                            .delete()
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(this, "Serviço removido!", Toast.LENGTH_SHORT).show();
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(this, "Erro ao excluir: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            });
                })
                .setNegativeButton("Não", null)
                .show();
    }
}