package com.brutha.salao;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreSettings;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.HashMap;
import java.util.Map;

public class CadLogUser extends AppCompatActivity {

    private TextInputEditText txtTelefone, txtNomeUsuario, txtSenha, txtNomeEmpresa, txtEmail;
    private Button btnSalvar, btnCancelar;
    private ImageButton btnConfig;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    @SuppressLint("WrongViewCast")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        FirebaseFirestoreSettings settings = new FirebaseFirestoreSettings.Builder()
                .setPersistenceEnabled(false)
                .build();
        db.setFirestoreSettings(settings);

        txtTelefone = findViewById(R.id.textInputTelefone);
        txtNomeEmpresa = findViewById(R.id.textInpNomeEmpresa);
        txtNomeUsuario = findViewById(R.id.txtNome);
        txtSenha = findViewById(R.id.textInputSenha);
        txtEmail = findViewById(R.id.textInpEmail);

        btnSalvar = findViewById(R.id.btnSalvarEmp);
        btnCancelar = findViewById(R.id.btnCancelarRegistroEmpresa);

        btnSalvar.setOnClickListener(v -> validarECadastrarUsuario());

        btnCancelar.setOnClickListener(v -> {
            startActivity(new Intent(CadLogUser.this, MainActivity.class));
            finish();
        });

        btnConfig.setOnClickListener(v -> {
            startActivity(new Intent(CadLogUser.this, cad_emp.class));
            finish();
        });
    }

    private boolean telefoneValido(String telefone) {
        return telefone != null && telefone.matches("^\\d{11}$");
    }

    private void validarECadastrarUsuario() {
        String telefone = txtTelefone.getText().toString().trim();
        String nomeEstabelecimento = txtNomeEmpresa.getText().toString().trim();
        String nomeUsuario = txtNomeUsuario.getText().toString().trim();
        String senha = txtSenha.getText().toString().trim();

        if (telefone.isEmpty()) {
            txtTelefone.setError("Informe o telefone");
            return;
        }
        if (!telefoneValido(telefone)) {
            txtTelefone.setError("Digite 11 números");
            return;
        }
        if (nomeEstabelecimento.isEmpty()) {
            txtNomeEmpresa.setError("Informe o nome da empresa");
            return;
        }
        if (nomeUsuario.isEmpty()) {
            txtNomeUsuario.setError("Informe o seu nome");
            return;
        }
        String email = txtEmail.getText().toString().trim();
        if (email.isEmpty() || !email.contains("@")) {
            txtEmail.setError("Informe o e-mail");
            return;
        }
        if (senha.length() < 6) {
            txtSenha.setError("A senha deve ter no mínimo 6 caracteres");
            return;
        }

        verificarEstabelecimento(nomeEstabelecimento, telefone, nomeUsuario, senha, email);
    }

    private String normalizarTexto(String texto) {
        if (texto == null) return "";
        return texto.toLowerCase()
                .trim()
                .replaceAll("[áàãâä]", "a")
                .replaceAll("[éèêë]", "e")
                .replaceAll("[íìîï]", "i")
                .replaceAll("[óòõôö]", "o")
                .replaceAll("[úùûü]", "u")
                .replaceAll("[ç]", "c");
    }

    private void verificarEstabelecimento(String nomeEst, String telefone, String nomeUsuario, String senha, String email) {

        String nomeNormalizado = normalizarTexto(nomeEst);

        db.collection("estabelecimentos")
                .get()
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        Toast.makeText(this, "Erro ao consultar estabelecimentos!", Toast.LENGTH_LONG).show();
                        return;
                    }

                    for (QueryDocumentSnapshot doc : task.getResult()) {

                        String nomeFirebase = doc.getString("nomeUsuario");
                        if (nomeFirebase == null) continue;

                        String nomeFirebaseNormalizado = normalizarTexto(nomeFirebase);

                        if (nomeFirebaseNormalizado.equals(nomeNormalizado)) {
                            salvarUsuario(telefone, nomeUsuario, senha, doc.getId(), email);
                            return;
                        }
                    }

                    txtNomeEmpresa.setError("Nome oficial não encontrado");
                    Toast.makeText(this, "Empresa não encontrada.", Toast.LENGTH_LONG).show();
                });
    }

    private String normalizarTelefone(String telefone) {
        String digitos = telefone.replaceAll("[^0-9]", "");
        if (digitos.startsWith("55")) return "+" + digitos;
        return "+55" + digitos;
    }

    private void salvarUsuario(String telefone, String nomeUsuario, String senha, String estabelecimentoId, String email) {
        String telefoneFormatado = normalizarTelefone(telefone);

        // Verifica se já existe usuário no Firestore
        db.collection("usuarios")
                .whereEqualTo("telefone", telefoneFormatado)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        Toast.makeText(this, "Telefone já cadastrado!", Toast.LENGTH_LONG).show();
                        return;
                    }

                    // 🔹 Cria usuário no Firebase Auth
                    mAuth.createUserWithEmailAndPassword(email, senha)
                            .addOnSuccessListener(authResult -> {

                                // 🔹 Depois salva dados adicionais no Firestore
                                Map<String, Object> usuario = new HashMap<>();
                                usuario.put("telefone", telefoneFormatado);
                                usuario.put("nome", nomeUsuario);
                                usuario.put("tipoLogin", "manual");
                                usuario.put("senha", senha);
                                usuario.put("estabelecimentoId", estabelecimentoId);
                                usuario.put("role", "cliente");
                                usuario.put("isAdmin", false);
                                usuario.put("email",email);

                                db.collection("usuarios")
                                        .add(usuario)
                                        .addOnSuccessListener(a -> {
                                            Toast.makeText(this, "Cadastro realizado com sucesso!", Toast.LENGTH_SHORT).show();
                                            startActivity(new Intent(CadLogUser.this, MainActivity.class));
                                            finish();
                                        })
                                        .addOnFailureListener(e -> Toast.makeText(this, "Erro Firestore: " + e.getMessage(), Toast.LENGTH_LONG).show());

                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(this, "Erro ao criar conta no Auth: " + e.getMessage(), Toast.LENGTH_LONG).show();
                            });

                })
                .addOnFailureListener(e -> Toast.makeText(this, "Erro ao verificar telefone: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }



}
