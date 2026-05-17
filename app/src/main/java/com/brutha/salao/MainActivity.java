package com.brutha.salao;

import android.animation.Animator;
import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewAnimationUtils;
import android.view.animation.AccelerateInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.SignInButton;
import com.google.android.gms.common.api.ApiException;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class MainActivity extends AppCompatActivity {

    private static final int RC_SIGN_IN = 9001;
    private EditText txtLogin, txtSenha;
    private Button btnEntrar;
    private SignInButton btnGoogle;
    private TextView textResetSenha;

    public GoogleSignInClient mGoogleSignInClient;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private CardView cardInicial, telaCadEmpresa, telaLostPwd, cardLogin, cardRegistro;

    @SuppressLint({"MissingInflatedId", "WrongViewCast"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        inicializarComponentes();
        configurarCliques();

        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            verificarUsuarioLogado(currentUser);
        } else {
            startRevealAnimation();
        }
    }

    private void inicializarComponentes() {
        txtLogin = findViewById(R.id.textlogin);
        txtSenha = findViewById(R.id.textSenha);
        btnEntrar = findViewById(R.id.btnEntrar);
        btnGoogle = findViewById(R.id.btnGoogle);
        textResetSenha = findViewById(R.id.textResetSenha);
        cardInicial = findViewById(R.id.cardInicial);
        cardLogin = findViewById(R.id.cardLogin);
        cardRegistro = findViewById(R.id.cardRegistro);
        telaCadEmpresa = findViewById(R.id.telaCadEmpresa);
        telaLostPwd = findViewById(R.id.telaLostPwd);
    }

    private void configurarCliques() {
        findViewById(R.id.btnAcessar).setOnClickListener(v -> trocarCard(cardInicial, cardLogin));
        findViewById(R.id.btnRegistrar).setOnClickListener(v -> trocarCard(cardInicial, cardRegistro));
        findViewById(R.id.textCadEmpresa).setOnClickListener(v -> trocarCard(cardRegistro, telaCadEmpresa));
        textResetSenha.setOnClickListener(v -> trocarCard(cardLogin, telaLostPwd));
        findViewById(R.id.btnCancelarRegistro).setOnClickListener(v -> trocarCard(cardRegistro, cardInicial));
        findViewById(R.id.btnCancelarRegistroEmpresa).setOnClickListener(v -> trocarCard(telaCadEmpresa, cardRegistro));
        btnEntrar.setOnClickListener(v -> loginManual());
        btnGoogle.setOnClickListener(v -> signInWithGoogle());
        findViewById(R.id.btnSalvarRegistro).setOnClickListener(v -> validarECadastrarUsuario());
        findViewById(R.id.btnSalvarEmp).setOnClickListener(v -> salvarNovoEstabelecimento());
    }

    // --- CORREÇÃO AQUI: MÉTODO verificarUsuarioLogado ---
    private void verificarUsuarioLogado(FirebaseUser user) {
        db.collection("usuarios").document(user.getUid())
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String userName = documentSnapshot.getString("nome");
                        String estabelecimentoId = documentSnapshot.getString("estabelecimentoId");

                        if (estabelecimentoId == null || estabelecimentoId.isEmpty()) {
                            mAuth.signOut();
                            startRevealAnimation();
                            return;
                        }

                        Intent intent = new Intent(MainActivity.this, PrincipalActivityNew.class);
                        // AJUSTE: Usando as constantes da AgendaUser para garantir que as chaves batam
                        intent.putExtra(AgendaUser.EXTRA_LOGGED_IN_USER_NAME, userName);
                        intent.putExtra(AgendaUser.EXTRA_LOGGED_IN_USER_ESTABELECIMENTO_ID, estabelecimentoId);
                        startActivity(intent);
                        finish();
                    } else {
                        mAuth.signOut();
                        startRevealAnimation();
                    }
                }).addOnFailureListener(e -> startRevealAnimation());
    }

    // --- CORREÇÃO AQUI: MÉTODO loginManual ---
    private void loginManual() {
        String loginTelefone = txtLogin.getText().toString().trim();
        String senha = txtSenha.getText().toString();

        if (loginTelefone.isEmpty() || senha.isEmpty()) {
            Toast.makeText(this, "Preencha Login e Senha.", Toast.LENGTH_SHORT).show();
            return;
        }

        String telefoneFormatado = formatarTelefoneParaE164(loginTelefone);

        db.collection("usuarios")
                .whereEqualTo("telefone", telefoneFormatado)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        DocumentSnapshot document = querySnapshot.getDocuments().get(0);
                        String senhaSalva = document.getString("senha");
                        if (senhaSalva != null && senha.equals(senhaSalva)) {
                            String userName = document.getString("nome");
                            String estId = document.getString("estabelecimentoId");

                            Intent intent = new Intent(MainActivity.this, PrincipalActivityNew.class);
                            // AJUSTE: Usando as constantes da AgendaUser
                            intent.putExtra(AgendaUser.EXTRA_LOGGED_IN_USER_NAME, userName);
                            intent.putExtra(AgendaUser.EXTRA_LOGGED_IN_USER_ESTABELECIMENTO_ID, estId);
                            startActivity(intent);
                            finish();
                        } else {
                            Toast.makeText(this, "Senha incorreta.", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(this, "Usuário não encontrado.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void validarECadastrarUsuario() {
        EditText txtTelefone = findViewById(R.id.textInputTelefone);
        EditText txtNomeEmpresa = findViewById(R.id.textInpCadNomeEmpresa);
        EditText txtNomeUsuario = findViewById(R.id.txtCadNome);
        EditText txtEmail = findViewById(R.id.textInpEmail);
        EditText txtSenhaReg = findViewById(R.id.textInputSenha);

        String tel = txtTelefone.getText().toString().trim();
        String nomeEmp = txtNomeEmpresa.getText().toString().trim();
        String nomeUser = txtNomeUsuario.getText().toString().trim();
        String email = txtEmail.getText().toString().trim();
        String senha = txtSenhaReg.getText().toString().trim();

        if (tel.isEmpty() || nomeEmp.isEmpty() || nomeUser.isEmpty() || email.isEmpty() || senha.length() < 6) {
            Toast.makeText(this, "Preencha todos os campos", Toast.LENGTH_SHORT).show();
            return;
        }

        db.collection("estabelecimentos")
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    String estId = null;
                    for (QueryDocumentSnapshot doc : querySnapshot) {
                        if (nomeEmp.equalsIgnoreCase(doc.getString("nomeUsuario"))) {
                            estId = doc.getId();
                            break;
                        }
                    }

                    if (estId != null) {
                        efetuarCadastroUsuarioFirebase(email, senha, tel, nomeUser, estId);
                    } else {
                        Toast.makeText(this, "Empresa não encontrada!", Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void efetuarCadastroUsuarioFirebase(String email, String senha, String tel, String nome, String estId) {
        mAuth.createUserWithEmailAndPassword(email, senha).addOnSuccessListener(authResult -> {
            String uid = authResult.getUser().getUid();
            Map<String, Object> user = new HashMap<>();
            user.put("nome", nome);
            user.put("telefone", formatarTelefoneParaE164(tel));
            user.put("estabelecimentoId", estId);
            user.put("email", email);
            user.put("tipoLogin", "manual");
            user.put("role", "cliente");
            user.put("senha", senha);

            db.collection("usuarios").document(uid).set(user).addOnSuccessListener(a -> {
                Toast.makeText(this, "Cadastro realizado!", Toast.LENGTH_SHORT).show();
                trocarCard(cardRegistro, cardInicial);
            });
        });
    }

    private void salvarNovoEstabelecimento() {
        EditText editNomeEmp = findViewById(R.id.textInpNomeEmpresa);
        EditText editCnpj = findViewById(R.id.txtNome);

        String nome = editNomeEmp.getText().toString().trim();
        String cnpj = editCnpj.getText().toString().replaceAll("[^\\d]", "");

        if (nome.isEmpty() || cnpj.length() < 14) {
            Toast.makeText(this, "Nome ou CNPJ inválido", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> empresa = new HashMap<>();
        empresa.put("nomeUsuario", nome);
        empresa.put("cnpj", cnpj);
        empresa.put("status", "pendente_admin");
        empresa.put("criadoEm", System.currentTimeMillis());

        db.collection("estabelecimentos")
                .document("emp_" + UUID.randomUUID().toString().substring(0, 8))
                .set(empresa)
                .addOnSuccessListener(a -> {
                    Toast.makeText(this, "Empresa enviada para aprovação!", Toast.LENGTH_LONG).show();
                    trocarCard(telaCadEmpresa, cardInicial);
                });
    }

    private void trocarCard(View cardAtual, View proximoCard) {
        cardAtual.animate().translationY(300f).alpha(0f).setDuration(300).withEndAction(() -> {
            cardAtual.setVisibility(View.GONE);
            cardAtual.setTranslationY(0f);
            cardAtual.setAlpha(1f);
            proximoCard.setTranslationY(300f);
            proximoCard.setAlpha(0f);
            proximoCard.setVisibility(View.VISIBLE);
            proximoCard.animate().translationY(0f).alpha(1f).setDuration(300).start();
        }).start();
    }

    private String formatarTelefoneParaE164(String telefone) {
        // Remove tudo que não for número
        String apenasDigitos = telefone.replaceAll("[^0-9]", "");

        // Se o usuário digitou com 55 no início (ex: 551399719...), remove o 55 para padronizar
        if (apenasDigitos.startsWith("55") && apenasDigitos.length() > 11) {
            apenasDigitos = apenasDigitos.substring(2);
        }

        // Agora temos apenas o DDD + Número (ex: 13997190508)
        return "+55" + apenasDigitos;
    }

    private void signInWithGoogle() {
        Intent signInIntent = mGoogleSignInClient.getSignInIntent();
        startActivityForResult(signInIntent, RC_SIGN_IN);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == RC_SIGN_IN) {
            try {
                GoogleSignInAccount account = GoogleSignIn.getSignedInAccountFromIntent(data).getResult(ApiException.class);
                if (account != null) firebaseAuthWithGoogle(account.getIdToken());
            } catch (ApiException e) {
                Toast.makeText(this, "Erro Google: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
    }

    private void firebaseAuthWithGoogle(String idToken) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        mAuth.signInWithCredential(credential).addOnCompleteListener(this, task -> {
            if (task.isSuccessful()) {
                FirebaseUser user = mAuth.getCurrentUser();
                if (user != null) checkGoogleUserFirestore(user);
            }
        });
    }

    private void checkGoogleUserFirestore(FirebaseUser user) {
        db.collection("usuarios").document(user.getUid()).get().addOnSuccessListener(doc -> {
            if (doc.exists()) {
                verificarUsuarioLogado(user);
            } else {
                promptForEstablishmentName(user);
            }
        });
    }

    private void promptForEstablishmentName(FirebaseUser user) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Cadastro Necessário");
        final EditText input = new EditText(this);
        input.setHint("Nome da Empresa (Exato)");
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 20, 50, 20);
        layout.addView(input);
        builder.setView(layout);
        builder.setPositiveButton("Confirmar", (dialog, which) -> validateEstablishmentAndCreateGoogleUser(user, input.getText().toString().trim()));
        builder.setNegativeButton("Cancelar", (dialog, which) -> { mAuth.signOut(); mGoogleSignInClient.signOut(); });
        builder.show();
    }

    private void validateEstablishmentAndCreateGoogleUser(FirebaseUser user, String nomeEmpresa) {
        db.collection("estabelecimentos").get().addOnSuccessListener(querySnapshot -> {
            boolean encontrado = false;
            String estId = "";
            for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                if (nomeEmpresa.equalsIgnoreCase(doc.getString("nomeUsuario"))) {
                    encontrado = true;
                    estId = doc.getId();
                    break;
                }
            }
            if (encontrado) {
                criarRegistroUsuarioGoogle(user, estId);
            } else {
                Toast.makeText(this, "Empresa não existe.", Toast.LENGTH_SHORT).show();
                mAuth.signOut();
            }
        });
    }

    private void criarRegistroUsuarioGoogle(FirebaseUser user, String estId) {
        Map<String, Object> u = new HashMap<>();
        u.put("email", user.getEmail());
        u.put("nome", user.getDisplayName());
        u.put("estabelecimentoId", estId);
        u.put("tipoLogin", "google");
        u.put("role", "cliente");

        db.collection("usuarios").document(user.getUid()).set(u).addOnSuccessListener(a -> solicitarTelefoneGoogle(user, estId));
    }

    private void solicitarTelefoneGoogle(FirebaseUser user, String estId) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Telefone");
        final EditText input = new EditText(this);
        input.setHint("DDD + Número");
        builder.setView(input);
        builder.setPositiveButton("Salvar", (dialog, which) -> {
            db.collection("usuarios").document(user.getUid()).update("telefone", "+55" + input.getText().toString())
                    .addOnSuccessListener(a -> verificarUsuarioLogado(user));
        });
        builder.show();
    }

    private void startRevealAnimation() {
        View root = findViewById(android.R.id.content);
        root.post(() -> {
            int cx = root.getWidth() / 2;
            int cy = root.getHeight() / 2;
            float end = (float) Math.hypot(root.getWidth(), root.getHeight());
            Animator anim = ViewAnimationUtils.createCircularReveal(root, cx, cy, 0f, end);
            anim.setDuration(650);
            anim.setInterpolator(new AccelerateInterpolator());
            anim.start();
        });
    }
}