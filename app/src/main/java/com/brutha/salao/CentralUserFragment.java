package com.brutha.salao;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;

public class CentralUserFragment extends Fragment {

    private ListView listView;
    private ArrayList<Central_user> listaUsuarios;
    private CentralUserAdapter adapter;
    private int usuarioSelecionado = -1;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String estabelecimentoIdAdmin;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_central, container, false);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        listView = view.findViewById(R.id.listUsers);
        FloatingActionButton btnAcoes = view.findViewById(R.id.btnRemoverUser);

        listaUsuarios = new ArrayList<>();
        adapter = new CentralUserAdapter(requireContext(), listaUsuarios);
        listView.setAdapter(adapter);

        verificarPermissaoERecuperarDados();

        listView.setOnItemClickListener((parent, v, position, id) -> {
            usuarioSelecionado = position;
            adapter.setPosicaoSelecionada(position);
            Toast.makeText(getContext(), "Selecionado: " + listaUsuarios.get(position).getNome(), Toast.LENGTH_SHORT).show();
        });

        btnAcoes.setOnClickListener(v -> {
            if (usuarioSelecionado != -1) {
                mostrarDialogoDeOpcoes();
            } else {
                Toast.makeText(getContext(), "Selecione um usuário primeiro!", Toast.LENGTH_SHORT).show();
            }
        });

        return view;
    }

    private void verificarPermissaoERecuperarDados() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        db.collection("usuarios").document(user.getUid()).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists() && isAdded()) {
                        estabelecimentoIdAdmin = doc.getString("estabelecimentoId");
                        String meuRole = doc.getString("role");
                        String meuNome = doc.getString("nome");

                        Log.d("TESTE_LISTA", "Logado como: " + meuNome + " | EstId: " + estabelecimentoIdAdmin);
                        carregarUsuarios(estabelecimentoIdAdmin, meuRole, meuNome, user.getUid());
                    }
                });
    }

    private void carregarUsuarios(String estId, String meuRole, String meuNome, String meuUid) {
        if (estId == null) return;

        db.collection("usuarios")
                .whereEqualTo("estabelecimentoId", estId)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!isAdded()) return;

                    listaUsuarios.clear();
                    for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                        String idUsuario = doc.getId();
                        String nomeUsuario = doc.getString("nome");
                        String cadastradoPor = doc.getString("cadastradoPor");

                        // LOG PARA DEBUG - Verifique isso no Logcat
                        Log.d("TESTE_LISTA", "Encontrei no DB: " + nomeUsuario + " | Cadastrado por: " + cadastradoPor);

                        // 1. Pular a si mesmo
                        if (idUsuario.equals(meuUid)) continue;

                        // 2. Filtro de Hierarquia (Se não for Admin, só vê quem cadastrou)
                        if (!"Admin".equalsIgnoreCase(meuRole)) {
                            if (cadastradoPor == null || !cadastradoPor.equalsIgnoreCase(meuNome)) {
                                Log.d("TESTE_LISTA", "Ocultando " + nomeUsuario + " porque a Rosangela não é Admin e não o cadastrou.");
                                continue;
                            }
                        }

                        listaUsuarios.add(new Central_user(
                                doc.getString("telefone"),
                                doc.getString("email"),
                                nomeUsuario
                        ));
                    }
                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> Log.e("TESTE_LISTA", "Erro na busca", e));
    }

    private void mostrarDialogoDeOpcoes() {
        Central_user usuario = listaUsuarios.get(usuarioSelecionado);
        new AlertDialog.Builder(requireContext())
                .setTitle("Opções")
                .setMessage("Usuário: " + usuario.getNome())
                .setNeutralButton("Tornar Funcionário", (dialog, which) -> alterarParaFuncionario(usuarioSelecionado))
                .setPositiveButton("Excluir", (dialog, which) -> confirmarExclusao(usuarioSelecionado))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void alterarParaFuncionario(int pos) {
        Central_user usuario = listaUsuarios.get(pos);
        db.collection("usuarios")
                .whereEqualTo("email", usuario.getEmail())
                .whereEqualTo("estabelecimentoId", estabelecimentoIdAdmin)
                .get()
                .addOnSuccessListener(query -> {
                    if (!query.isEmpty()) {
                        query.getDocuments().get(0).getReference().update("role", "Funcionario")
                                .addOnSuccessListener(aVoid -> limparSelecaoERecarregar());
                    }
                });
    }

    private void confirmarExclusao(int pos) {
        Central_user usuario = listaUsuarios.get(pos);
        new AlertDialog.Builder(requireContext())
                .setTitle("Atenção")
                .setMessage("Remover " + usuario.getNome() + "?")
                .setPositiveButton("Sim", (dialog, which) -> removerUsuario(pos))
                .setNegativeButton("Não", null).show();
    }

    private void removerUsuario(int pos) {
        Central_user usuario = listaUsuarios.get(pos);
        db.collection("usuarios")
                .whereEqualTo("email", usuario.getEmail())
                .whereEqualTo("estabelecimentoId", estabelecimentoIdAdmin)
                .get()
                .addOnSuccessListener(query -> {
                    for (DocumentSnapshot doc : query.getDocuments()) { doc.getReference().delete(); }
                    limparSelecaoERecarregar();
                });
    }

    private void limparSelecaoERecarregar() {
        usuarioSelecionado = -1;
        adapter.setPosicaoSelecionada(-1);
        verificarPermissaoERecuperarDados();
    }
}