package com.brutha.salao;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

public class PromocoesActivity extends AppCompatActivity {

    private static final int PICK_IMAGE_REQUEST = 1;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private List<String> listaTelefones = new ArrayList<>();
    private List<Uri> listaUrisImagens = new ArrayList<>();
    private int indiceAtual = 0;

    private EditText editMensagem;
    private Button btnEnviar, btnSelecionarImg;
    private CardView cardPreview;
    private RecyclerView recyclerPreview;
    private ImagePreviewAdapter imageAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_promocoes_tela);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        Toolbar toolbar = findViewById(R.id.toolbarCentral);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        toolbar.setNavigationOnClickListener(v -> finish());

        editMensagem = findViewById(R.id.editMensagemPromo);
        btnEnviar = findViewById(R.id.btnDispararPromocao);
        btnSelecionarImg = findViewById(R.id.btnSelecionarImagem);
        cardPreview = findViewById(R.id.cardPreviewImagens);
        recyclerPreview = findViewById(R.id.recyclerImagensPreview);

        imageAdapter = new ImagePreviewAdapter();
        recyclerPreview.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        recyclerPreview.setAdapter(imageAdapter);

        btnEnviar.setEnabled(false);
        btnEnviar.setAlpha(0.5f);

        btnSelecionarImg.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("image/*");
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            startActivityForResult(Intent.createChooser(intent, "Selecione Imagens"), PICK_IMAGE_REQUEST);
        });

        editMensagem.addTextChangedListener(new TextWatcher() {
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { validarBotao(); }
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void afterTextChanged(Editable s) {}
        });

        btnEnviar.setOnClickListener(v -> {
            if (indiceAtual == 0) {
                identificarUsuarioEBuscarClientes();
            } else {
                processarEnvio();
            }
        });
    }

    private void validarBotao() {
        boolean temTexto = !editMensagem.getText().toString().trim().isEmpty();
        boolean temImagem = !listaUrisImagens.isEmpty();
        btnEnviar.setEnabled(temTexto || temImagem);
        btnEnviar.setAlpha(btnEnviar.isEnabled() ? 1f : 0.5f);
        cardPreview.setVisibility(temImagem ? View.VISIBLE : View.GONE);
    }

    private void identificarUsuarioEBuscarClientes() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "Usuário não autenticado", Toast.LENGTH_SHORT).show();
            return;
        }

        // Primeiro, descobrimos os dados de quem está enviando
        db.collection("usuarios").document(user.getUid()).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String estId = documentSnapshot.getString("estabelecimentoId");
                        String role = documentSnapshot.getString("role");
                        String meuNome = documentSnapshot.getString("nome");

                        if (estId != null) {
                            buscarClientesFiltrados(estId, role, meuNome);
                        } else {
                            Toast.makeText(this, "Erro: Estabelecimento não encontrado.", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Erro ao validar acesso.", Toast.LENGTH_SHORT).show());
    }

    private void buscarClientesFiltrados(String estId, String role, String meuNome) {
        indiceAtual = 0;
        listaTelefones.clear();

        // Query base: Mesma empresa e apenas quem é cliente
        Query query = db.collection("usuarios")
                .whereEqualTo("estabelecimentoId", estId)
                .whereEqualTo("role", "cliente");

        // Se for Funcionário, filtra apenas os clientes que ele cadastrou
        if ("Funcionario".equals(role)) {
            query = query.whereEqualTo("cadastradoPor", meuNome);
        }

        query.get().addOnSuccessListener(queryDocumentSnapshots -> {
            for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                String tel = doc.getString("telefone");
                if (tel != null && !tel.isEmpty()) {
                    String apenasNumeros = tel.replaceAll("\\D", "");
                    if (apenasNumeros.startsWith("55")) {
                        apenasNumeros = apenasNumeros.substring(2);
                    }
                    listaTelefones.add(apenasNumeros);
                }
            }

            if (!listaTelefones.isEmpty()) {
                processarEnvio();
            } else {
                Toast.makeText(this, "Nenhum cliente disponível para sua conta.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void processarEnvio() {
        if (indiceAtual >= listaTelefones.size()) {
            Toast.makeText(this, "Campanha finalizada!", Toast.LENGTH_LONG).show();
            btnEnviar.setText("ENVIAR PARA TODOS");
            indiceAtual = 0;
            return;
        }

        String numLimpo = listaTelefones.get(indiceAtual);
        String telParaWhatsApp = "55" + numLimpo;
        String msg = editMensagem.getText().toString().trim();

        try {
            if (!listaUrisImagens.isEmpty()) {
                Intent intent = new Intent(Intent.ACTION_SEND_MULTIPLE);
                intent.setType("image/*");
                intent.setPackage("com.whatsapp");
                intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, new ArrayList<>(listaUrisImagens));
                intent.putExtra(Intent.EXTRA_TEXT, msg);
                intent.putExtra("jid", telParaWhatsApp + "@s.whatsapp.net");
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                indiceAtual++;
                startActivity(intent);
            } else {
                String url = "https://api.whatsapp.com/send?phone=" + telParaWhatsApp + "&text=" + URLEncoder.encode(msg, "UTF-8");
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setData(Uri.parse(url));
                indiceAtual++;
                startActivity(intent);
            }
        } catch (Exception e) {
            Toast.makeText(this, "Erro ao abrir WhatsApp", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null) {
            if (data.getClipData() != null) {
                int count = data.getClipData().getItemCount();
                for (int i = 0; i < count; i++) {
                    listaUrisImagens.add(data.getClipData().getItemAt(i).getUri());
                }
            } else if (data.getData() != null) {
                listaUrisImagens.add(data.getData());
            }
            imageAdapter.notifyDataSetChanged();
            validarBotao();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (indiceAtual > 0 && indiceAtual < listaTelefones.size()) {
            btnEnviar.setText("PRÓXIMO (" + (indiceAtual + 1) + "/" + listaTelefones.size() + ")");
        } else if (indiceAtual >= listaTelefones.size() && indiceAtual > 0) {
            btnEnviar.setText("CAMPANHA CONCLUÍDA");
            indiceAtual = 0;
        }
    }

    private class ImagePreviewAdapter extends RecyclerView.Adapter<ImagePreviewAdapter.ViewHolder> {
        @NonNull @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_imagem_preview, parent, false);
            return new ViewHolder(view);
        }
        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            holder.imgView.setImageURI(listaUrisImagens.get(position));
            holder.btnDelete.setOnClickListener(v -> {
                listaUrisImagens.remove(position);
                notifyDataSetChanged();
                validarBotao();
            });
        }
        @Override public int getItemCount() { return listaUrisImagens.size(); }
        class ViewHolder extends RecyclerView.ViewHolder {
            ImageView imgView, btnDelete;
            ViewHolder(View itemView) {
                super(itemView);
                imgView = itemView.findViewById(R.id.imgItemPreview);
                btnDelete = itemView.findViewById(R.id.btnRemoverImg);
            }
        }
    }
}