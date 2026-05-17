package com.brutha.salao;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class ServicosAdapter extends RecyclerView.Adapter<ServicosAdapter.ViewHolder> {

    private List<Servico> lista;
    private OnServicoClickListener editListener;
    private OnServicoClickListener deleteListener;

    // Interface genérica para tratar os cliques
    public interface OnServicoClickListener {
        void onServicoClick(Servico servico);
    }

    // Construtor atualizado para receber dois listeners
    public ServicosAdapter(List<Servico> lista, OnServicoClickListener editListener, OnServicoClickListener deleteListener) {
        this.lista = lista;
        this.editListener = editListener;
        this.deleteListener = deleteListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // AGORA USA O SEU LAYOUT BONITO
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_servico_moderno, parent, false);
        return new ViewHolder(v);
    }

    // Atualize o ViewHolder para achar os novos IDs
    class ViewHolder extends RecyclerView.ViewHolder {
        TextView txtNome, txtPreco;
        ViewHolder(View iv) {
            super(iv);
            txtNome = iv.findViewById(R.id.txtNomeServico);
            txtPreco = iv.findViewById(R.id.txtPrecoServico);
        }
    }
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Servico s = lista.get(position);

        holder.txtNome.setText(s.getNome());
        holder.txtPreco.setText("R$ " + String.format("%.2f", s.getPreco()));

        // Clique simples: EDITAR
        holder.itemView.setOnClickListener(v -> {
            if (editListener != null) editListener.onServicoClick(s);
        });

        // Clique longo: EXCLUIR
        holder.itemView.setOnLongClickListener(v -> {
            if (deleteListener != null) deleteListener.onServicoClick(s);
            return true;
        });
    }

    @Override
    public int getItemCount() { return lista.size(); }

}