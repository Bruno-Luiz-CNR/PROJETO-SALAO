package com.brutha.salao;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.drawerlayout.widget.DrawerLayout;

import com.bumptech.glide.Glide;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

public class PrincipalActivityNew extends AppCompatActivity {

    private static final int PICK_IMAGE_REQUEST = 101;
    private DrawerLayout drawerLayout;
    private ImageView imgPerfilNav;
    private String loggedInUserName, estabelecimentoId;
    private FirebaseFirestore db;
    private NavigationView navigationView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.principalactivitynew);

        db = FirebaseFirestore.getInstance();

        loggedInUserName = getIntent().getStringExtra(AgendaUser.EXTRA_LOGGED_IN_USER_NAME);
        estabelecimentoId = getIntent().getStringExtra(AgendaUser.EXTRA_LOGGED_IN_USER_ESTABELECIMENTO_ID);

        drawerLayout = findViewById(R.id.drawerLayout);
        navigationView = findViewById(R.id.navigationView);
        navigationView.setItemIconTintList(null);
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        View headerView = navigationView.getHeaderView(0);
        imgPerfilNav = headerView.findViewById(R.id.imgPerfilNav);
        TextView txtNome = headerView.findViewById(R.id.txtNomeUsuarioNav);
        TextView txtEmail = headerView.findViewById(R.id.txtEmailUsuarioNav);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (loggedInUserName != null && !loggedInUserName.isEmpty()) {
            txtNome.setText(loggedInUserName);
        } else if (user != null && user.getDisplayName() != null) {
            txtNome.setText(user.getDisplayName());
        } else {
            txtNome.setText("Usuário");
        }

        if (user != null) {
            txtEmail.setText(user.getEmail());
            if (user.getPhotoUrl() != null) {
                Glide.with(this).load(user.getPhotoUrl()).centerCrop().placeholder(R.drawable.ic_usuario_placeholder).into(imgPerfilNav);
            }
        } else {
            String emailManual = getIntent().getStringExtra("USER_EMAIL");
            txtEmail.setText(emailManual != null ? emailManual : "");
        }

        imgPerfilNav.setOnClickListener(v -> abrirGaleria());

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(this, drawerLayout, toolbar, R.string.open, R.string.close);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();


        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();

            if (id == R.id.btnAgenda) {
                abrirAgenda();
            } else if (id == R.id.btnPromocao) {
                // Mesma lógica para todos
                abrirFragmentGenerico(new PromocoesFragment());
            } else if (id == R.id.btnConfigAdm) {
                // Mesma lógica para todos
                abrirFragmentGenerico(new CentralUserFragment());
            } else if (id == R.id.btnCadastro) {
                // Mesma lógica para todos
                abrirFragmentGenerico(new ServicosConfigFragment());
            }

            drawerLayout.closeDrawers();
            return true;
        });

        esconderItensSeNaoForAdmin();
    }
    private void abrirFragmentGenerico(androidx.fragment.app.Fragment fragment) {
        // Garante que o container de fragmentos apareça
        findViewById(R.id.fragment_container).setVisibility(View.VISIBLE);

        Bundle args = new Bundle();
        args.putString("estabelecimentoId", estabelecimentoId);
        fragment.setArguments(args);

        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit();
    }

    private void checarAcessoAdmFragment(androidx.fragment.app.Fragment fragmentDestino) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            db.collection("usuarios").document(user.getUid()).get()
                    .addOnSuccessListener(doc -> {
                        String role = doc.getString("role");
                        if ("Admin".equalsIgnoreCase(role) || "Funcionario".equalsIgnoreCase(role)) {

                            // Passa o ID do estabelecimento para o fragmento
                            Bundle args = new Bundle();
                            args.putString("estabelecimentoId", estabelecimentoId);
                            fragmentDestino.setArguments(args);

                            getSupportFragmentManager().beginTransaction()
                                    .replace(R.id.fragment_container, fragmentDestino)
                                    .addToBackStack(null)
                                    .commit();

                            findViewById(R.id.fragment_container).setVisibility(View.VISIBLE);
                        } else {
                            Toast.makeText(this, "Acesso negado.", Toast.LENGTH_SHORT).show();
                        }
                    });
        }
    }

    private void checarAcessoExclusivoAdmin(Class<?> destino) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            db.collection("usuarios").document(user.getUid()).get()
                    .addOnSuccessListener(doc -> {
                        String role = doc.getString("role");
                        if ("Admin".equals(role)) {

                            // Garante que o container de fragmentos apareça
                            findViewById(R.id.fragment_container).setVisibility(View.VISIBLE);

                            ServicosConfigFragment fragment = new ServicosConfigFragment();
                            Bundle args = new Bundle();
                            args.putString("estabelecimentoId", estabelecimentoId);
                            fragment.setArguments(args);

                            getSupportFragmentManager().beginTransaction()
                                    .replace(R.id.fragment_container, fragment)
                                    .addToBackStack(null)
                                    .commit();

                        } else {
                            Toast.makeText(this, "Acesso restrito ao Administrador.", Toast.LENGTH_SHORT).show();
                        }
                    });
        }
    }

    private void checarAcessoAdm(Class<?> destino) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            db.collection("usuarios").document(user.getUid()).get()
                    .addOnSuccessListener(doc -> validarAdminEDirecionar(doc, destino))
                    .addOnFailureListener(e -> Toast.makeText(this, "Erro ao validar acesso.", Toast.LENGTH_SHORT).show());
        } else {
            verificarAdminManual(destino);
        }
    }

    private void validarAdminEDirecionar(DocumentSnapshot doc, Class<?> destino) {
        String roleValue = doc.getString("role");
        if (doc.exists() && ("Admin".equals(roleValue) || "Funcionario".equals(roleValue))) {
            startActivity(new Intent(this, destino));
        } else {
            Toast.makeText(this, "Acesso negado.", Toast.LENGTH_LONG).show();
        }
    }

    private void verificarAdminManual(Class<?> destino) {
        if (loggedInUserName == null || estabelecimentoId == null) return;

        db.collection("usuarios")
                .whereEqualTo("nome", loggedInUserName)
                .whereEqualTo("estabelecimentoId", estabelecimentoId)
                .get()
                .addOnSuccessListener(query -> {
                    if (!query.isEmpty()) {
                        validarAdminEDirecionar(query.getDocuments().get(0), destino);
                    } else {
                        Toast.makeText(this, "Usuário não encontrado.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void esconderItensSeNaoForAdmin() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user != null) {
            db.collection("usuarios").document(user.getUid()).get()
                    .addOnSuccessListener(this::aplicarVisibilidadeMenu);
        } else if (loggedInUserName != null && estabelecimentoId != null) {
            db.collection("usuarios")
                    .whereEqualTo("nome", loggedInUserName)
                    .whereEqualTo("estabelecimentoId", estabelecimentoId)
                    .get()
                    .addOnSuccessListener(query -> {
                        if (!query.isEmpty()) {
                            aplicarVisibilidadeMenu(query.getDocuments().get(0));
                        }
                    });
        }
    }

    private void aplicarVisibilidadeMenu(DocumentSnapshot doc) {
        String roleValue = doc.getString("role");

        // Admin: Vê tudo | Funcionario: Não vê o btnCadastro
        boolean eAdmin = "Admin".equals(roleValue);

        Menu menu = navigationView.getMenu();

        // Botão Central de Usuários (ConfigAdm)
        if (menu.findItem(R.id.btnConfigAdm) != null) {
            menu.findItem(R.id.btnConfigAdm).setVisible(eAdmin);
        }

        // Botão de Cadastro de Serviços (Preços) - SOMENTE ADMIN
        if (menu.findItem(R.id.btnCadastro) != null) {
            menu.findItem(R.id.btnCadastro).setVisible(eAdmin);
        }
    }


    private void abrirAgenda() {
        if (loggedInUserName == null || estabelecimentoId == null) {
            Toast.makeText(this, "Dados insuficientes para abrir agenda.", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(this, AgendaUser.class);
        intent.putExtra(AgendaUser.EXTRA_LOGGED_IN_USER_NAME, loggedInUserName);
        intent.putExtra(AgendaUser.EXTRA_LOGGED_IN_USER_ESTABELECIMENTO_ID, estabelecimentoId);
        startActivity(intent);
    }

    private void abrirGaleria() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null) {
            Uri imageUri = data.getData();
            Glide.with(this).load(imageUri).circleCrop().into(imgPerfilNav);
        }
    }
}