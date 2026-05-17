package com.brutha.salao;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreSettings;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class cad_emp extends AppCompatActivity {

    private EditText txtNomeEmpresa, txtCnpj;
    private Button btnSalvar, btnCancelar;
    private FirebaseFirestore db;
    private static final String TAG = "CadEmp";

    @SuppressLint("WrongViewCast")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Configuração inicial do Firestore
        FirebaseFirestoreSettings settings = new FirebaseFirestoreSettings.Builder()
                .setPersistenceEnabled(false)
                .build();

        db = FirebaseFirestore.getInstance();
        db.setFirestoreSettings(settings);

        // Inicialização dos campos do XML
        txtNomeEmpresa = findViewById(R.id.textInpNomeEmpresa);
        txtCnpj = findViewById(R.id.txtNome);

        // Inicialização dos botões
        btnSalvar = findViewById(R.id.btnSalvarEmp);
        btnCancelar = findViewById(R.id.btnCancelarRegistroEmpresa);

        btnSalvar.setOnClickListener(v -> salvarNovoEstabelecimento());

        btnCancelar.setOnClickListener(v -> {
            // Retorna para a tela de login (MainActivity)
            startActivity(new Intent(cad_emp.this, MainActivity.class));
            finish();
        });
    }

    /**
     * Limpa e valida o formato do CNPJ.
     * @param cnpj CNPJ com ou sem formatação.
     * @return CNPJ limpo (apenas 14 dígitos) se for válido, ou null.
     */
    private String limparCNPJ(String cnpj) {
        if (cnpj == null) return null;
        // Remove todos os caracteres não numéricos (pontos, traços, etc.)
        String cnpjLimpo = cnpj.replaceAll("[^\\d]", "");
        // Retorna o CNPJ limpo se tiver exatamente 14 dígitos
        return cnpjLimpo.length() == 14 ? cnpjLimpo : null;
    }

    private void salvarNovoEstabelecimento() {

        String nomeEmpresa = txtNomeEmpresa.getText() != null ? txtNomeEmpresa.getText().toString().trim() : "";
        String cnpjInput = txtCnpj.getText() != null ? txtCnpj.getText().toString().trim() : "";

        final String cnpjLimpo = limparCNPJ(cnpjInput);

        // -------------------------
        // 1. Validações de Campo e Formato
        // -------------------------

        if (nomeEmpresa.isEmpty()) {
            txtNomeEmpresa.setError("Informe o nome da empresa");
            return;
        }

        if (cnpjLimpo == null) {
            txtCnpj.setError("Informe um CNPJ válido com 14 dígitos");
            return;
        }

        // -------------------------
        // 2. Consulta CNPJ na Receita Federal (Async)
        // -------------------------
        Toast.makeText(this, "Consultando CNPJ, aguarde...", Toast.LENGTH_SHORT).show();
        consultarCNPJ(cnpjLimpo, nomeEmpresa);
    }

    /**
     * Executa a consulta do CNPJ em uma thread separada.
     * @param cnpjLimpo O CNPJ limpo (somente números) para consulta.
     * @param nomeEmpresa O nome da empresa digitado pelo usuário.
     */
    private void consultarCNPJ(final String cnpjLimpo, final String nomeEmpresa) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                String result = null;
                HttpURLConnection urlConnection = null;
                try {
                    // Endpoint gratuito para consulta de CNPJ - ReceitaWS
                    URL url = new URL("https://receitaws.com.br/v1/cnpj/" + cnpjLimpo);
                    urlConnection = (HttpURLConnection) url.openConnection();
                    urlConnection.setRequestMethod("GET");
                    urlConnection.setConnectTimeout(8000); // 8 segundos

                    int statusCode = urlConnection.getResponseCode();

                    if (statusCode == HttpURLConnection.HTTP_OK) {
                        BufferedReader reader = new BufferedReader(new InputStreamReader(urlConnection.getInputStream()));
                        StringBuilder response = new StringBuilder();
                        String line;
                        while ((line = reader.readLine()) != null) {
                            response.append(line);
                        }
                        result = response.toString();

                        // Processa o resultado JSON
                        JSONObject json = new JSONObject(result);
                        String status = json.optString("status");
                        String nomeApi = json.optString("nome");
                        String situacao = json.optString("situacao");

                        if ("OK".equals(status) && "ATIVA".equalsIgnoreCase(situacao)) {
                            // CNPJ encontrado e ativo! Procede com o cadastro.
                            runOnUiThread(() -> {
                                Toast.makeText(cad_emp.this, "CNPJ " + nomeApi + " encontrado e ativo!", Toast.LENGTH_LONG).show();
                                cadastrarEstabelecimento(nomeEmpresa, cnpjLimpo, nomeApi);
                            });
                        } else if ("ERROR".equals(status)) {
                            // Erro de CNPJ, geralmente: CNPJ inválido ou não encontrado.
                            final String erro = json.optString("message", "CNPJ não encontrado ou inválido.");
                            runOnUiThread(() -> {
                                txtCnpj.setError(erro);
                                Toast.makeText(cad_emp.this, "Falha na consulta: " + erro, Toast.LENGTH_LONG).show();
                            });
                        } else {
                            // CNPJ inativo, suspenso, etc.
                            runOnUiThread(() -> {
                                txtCnpj.setError("CNPJ com situação irregular: " + situacao);
                                Toast.makeText(cad_emp.this, "CNPJ inativo ou suspenso: " + situacao, Toast.LENGTH_LONG).show();
                            });
                        }

                    } else {
                        // Erro de rede ou servidor (404, 500 etc.)
                        runOnUiThread(() ->
                                Toast.makeText(cad_emp.this, "Erro na conexão com a API de CNPJ (Status: " + statusCode + ")", Toast.LENGTH_LONG).show()
                        );
                    }

                } catch (Exception e) {
                    Log.e(TAG, "Erro na consulta de CNPJ: " + e.getMessage());
                    runOnUiThread(() ->
                            Toast.makeText(cad_emp.this, "Erro inesperado na consulta do CNPJ. Tente novamente.", Toast.LENGTH_LONG).show()
                    );
                } finally {
                    if (urlConnection != null) {
                        urlConnection.disconnect();
                    }
                }
            }
        }).start();
    }

    /**
     * Salva o estabelecimento no Firestore APÓS a validação do CNPJ.
     * @param nomeEmpresa Nome digitado pelo usuário.
     * @param cnpjLimpo CNPJ limpo validado.
     * @param nomeOficial Nome retornado pela API da ReceitaWS.
     */
    private void cadastrarEstabelecimento(String nomeEmpresa, String cnpjLimpo, String nomeOficial) {

        // Gera um ID baseado na raiz do CNPJ e um sufixo aleatório
        final String estabelecimentoId = "emp_" + cnpjLimpo.substring(0, 8) + "_" + UUID.randomUUID().toString().substring(0, 4);

        Map<String, Object> estabelecimento = new HashMap<>();
        estabelecimento.put("nomeUsuario", nomeEmpresa);
        estabelecimento.put("nomeOficial", nomeOficial);
        estabelecimento.put("cnpj", cnpjLimpo);
        estabelecimento.put("criadoEm", System.currentTimeMillis());
        // Adicionamos um campo "status" para indicar que precisa de ativação/admin
        estabelecimento.put("status", "pendente_admin");

        db.collection("estabelecimentos")
                .document(estabelecimentoId)
                .set(estabelecimento)
                .addOnSuccessListener(aVoid -> {

                    // Sucesso no cadastro do estabelecimento
                    Toast.makeText(this, "Estabelecimento registrado com sucesso! ID de Acesso: " + estabelecimentoId, Toast.LENGTH_LONG).show();

                    // Redireciona para o Login ou próxima tela
                    startActivity(new Intent(cad_emp.this, MainActivity.class));
                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Erro ao salvar Estabelecimento: " + e.getMessage(), Toast.LENGTH_LONG).show()
                );
    }
}