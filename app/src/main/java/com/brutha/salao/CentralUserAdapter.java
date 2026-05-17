package com.brutha.salao;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import java.util.ArrayList;

public class CentralUserAdapter extends ArrayAdapter<Central_user> {

    private int posicaoSelecionada = -1;

    public CentralUserAdapter(Context context, ArrayList<Central_user> usuarios) {
        super(context, 0, usuarios);
    }

    public void setPosicaoSelecionada(int posicao) {
        this.posicaoSelecionada = posicao;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_usuario, parent, false);
        }

        Central_user usuario = getItem(position);

        // O root do item_usuario.xml deve ser obrigatoriamente um CardView
        CardView card = (CardView) convertView;

        // Feedback visual de seleção
        if (position == posicaoSelecionada) {
            card.setCardBackgroundColor(Color.parseColor("#E0E0E0"));
        } else {
            card.setCardBackgroundColor(Color.WHITE);
        }

        TextView txtNome = convertView.findViewById(R.id.txtNome);
        TextView txtEmail = convertView.findViewById(R.id.txtEmail);
        TextView txtTelefone = convertView.findViewById(R.id.txtTelefone);

        if (usuario != null) {
            txtNome.setText(usuario.getNome() != null ? usuario.getNome() : "Sem Nome");
            txtEmail.setText(usuario.getEmail() != null ? usuario.getEmail() : "Sem E-mail");
            txtTelefone.setText("📞 " + (usuario.getTelefone() != null ? usuario.getTelefone() : "N/A"));
        }

        return convertView;
    }
}