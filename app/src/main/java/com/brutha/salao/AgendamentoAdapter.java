package com.brutha.salao;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import java.util.List;

public class AgendamentoAdapter extends ArrayAdapter<AgendaUser.Agendamento> {

    private final LayoutInflater inflater;

    public AgendamentoAdapter(Context ctx, List<AgendaUser.Agendamento> items) {
        super(ctx, 0, items);
        inflater = LayoutInflater.from(ctx);
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        AgendaUser.Agendamento item = getItem(position);

        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_agendamento, parent, false);
        }

        TextView txtCliente = convertView.findViewById(R.id.txtCliente);
        TextView txtDataHora = convertView.findViewById(R.id.txtDataHora);
        TextView txtServicos = convertView.findViewById(R.id.txtServicos);
        TextView txtTotal = convertView.findViewById(R.id.txtTotal);
        TextView txtStatus = convertView.findViewById(R.id.txtStatus);

        if (item != null) {
            txtCliente.setText(item.cliente);
            txtDataHora.setText(item.data + " — " + item.horario);
            txtServicos.setText(item.servicos);
            txtTotal.setText("R$ " + String.format("%.2f", item.total));
            txtStatus.setText(item.status);
        }

        return convertView;
    }
}
