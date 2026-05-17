package com.brutha.salao;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ServicosConfigFragment extends Fragment {

    private EditText editNome, editPreco;
    private Button btnSalvar;
    private RecyclerView recycler;
    private ServicosAdapter adapter;
    private List<Servico> listaServicos = new ArrayList<>();
    private FirebaseFirestore db;
    private String estabelecimentoId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.activity_gerenciar_servicos, container, false);

        db = FirebaseFirestore.getInstance();

        if (getArguments() != null) {
            estabelecimentoId = getArguments().getString("estabelecimentoId");
        }

        editNome = view.findViewById(R.id.editNomeServico);
        editPreco = view.findViewById(R.id.editPrecoServico);
        btnSalvar = view.findViewById(R.id.btnSalvarServico);
        recycler = view.findViewById(R.id.recyclerServicosCadastrados);

        // APENAS UMA ATRIBUIÇÃO AQUI:
        adapter = new ServicosAdapter(
                listaServicos,
                this::mostrarDialogoEdicao, // Clique simples
                this::confirmarExclusao      // Clique longo
        );

        recycler.setLayoutManager(new LinearLayoutManager(getContext()));
        recycler.setAdapter(adapter);

        btnSalvar.setOnClickListener(v -> salvarServico());

        carregarServicos();

        return view;
    }

    private void carregarServicos() {
        if (estabelecimentoId == null) return;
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

    private void salvarServico() {
        String nome = editNome.getText().toString().trim();
        String precoStr = editPreco.getText().toString().trim();

        if (nome.isEmpty() || precoStr.isEmpty()) {
            Toast.makeText(getContext(), "Preencha tudo", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            double preco = Double.parseDouble(precoStr.replace(",", "."));

            Map<String, Object> servico = new HashMap<>();
            servico.put("nome", nome);
            servico.put("preco", preco);
            servico.put("estabelecimentoId", estabelecimentoId);

            db.collection("servicos").add(servico).addOnSuccessListener(ref -> {
                editNome.setText("");
                editPreco.setText("");
                Toast.makeText(getContext(), "Adicionado!", Toast.LENGTH_SHORT).show();
            });
        } catch (NumberFormatException e) {
            Toast.makeText(getContext(), "Formato de preço inválido", Toast.LENGTH_SHORT).show();
        }
    }

    // --- NOVA FUNÇÃO: DIÁLOGO PARA EDITAR ---
    private void mostrarDialogoEdicao(Servico s) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Editar Serviço");

        // Criamos campos de edição dentro do alerta
        View viewInflated = LayoutInflater.from(getContext()).inflate(R.layout.dialog_editar_servico, (ViewGroup) getView(), false);
        final EditText inputNome = viewInflated.findViewById(R.id.editNomeDialog);
        final EditText inputPreco = viewInflated.findViewById(R.id.editPrecoDialog);

        // Preenche com os dados atuais
        inputNome.setText(s.getNome());
        inputPreco.setText(String.valueOf(s.getPreco()));

        builder.setView(viewInflated);

        builder.setPositiveButton("Salvar Alterações", (dialog, which) -> {
            String novoNome = inputNome.getText().toString().trim();
            String novoPrecoStr = inputPreco.getText().toString().trim();

            if (!novoNome.isEmpty() && !novoPrecoStr.isEmpty()) {
                double novoPreco = Double.parseDouble(novoPrecoStr.replace(",", "."));
                atualizarNoFirebase(s.getId(), novoNome, novoPreco);
            }
        });

        builder.setNegativeButton("Cancelar", null);
        builder.show();
    }

    private void atualizarNoFirebase(String id, String nome, double preco) {
        Map<String, Object> dados = new HashMap<>();
        dados.put("nome", nome);
        dados.put("preco", preco);

        db.collection("servicos").document(id)
                .update(dados)
                .addOnSuccessListener(aVoid -> Toast.makeText(getContext(), "Atualizado com sucesso!", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(getContext(), "Erro ao atualizar", Toast.LENGTH_SHORT).show());
    }

    private void confirmarExclusao(Servico s) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Excluir")
                .setMessage("Remover " + s.getNome() + "?")
                .setPositiveButton("Sim", (d, w) -> db.collection("servicos").document(s.getId()).delete())
                .setNegativeButton("Não", null)
                .show();
    }
}