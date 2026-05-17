package com.brutha.salao;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.media.RingtoneManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;

public class AgendamentoReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {

        // 1. Captura os dados enviados pela AgendaUser
        String responsavel = intent.getStringExtra("responsavel");
        String data = intent.getStringExtra("data");
        String horario = intent.getStringExtra("horario");
        String servicos = intent.getStringExtra("servicos");
        String tipoLembrete = intent.getStringExtra("tipo_lembrete");

        // Fallbacks para evitar campos vazios na notificação
        if (responsavel == null) responsavel = "Barbeiro";
        if (horario == null) horario = "--:--";
        if (servicos == null) servicos = "Serviços agendados";

        String titulo;
        String mensagem;

        // 2. Lógica de Títulos e Mensagens Personalizadas
        if ("1 hora antes".equals(tipoLembrete)) {
            titulo = "Falta 1 Hora!";
            mensagem = "Lembrete: " + servicos + " com " + responsavel + " às " + horario + ".";
        } else if ("15 minutos antes".equals(tipoLembrete)) {
            titulo = "Está quase na hora!";
            mensagem = "Seu agendamento de " + servicos + " começa em 15 min (" + horario + ").";
        } else if ("Teste Imediato".equals(tipoLembrete)) {
            titulo = "Teste de Notificação!";
            mensagem = "Funcionou! O agendamento de " + servicos + " está configurado corretamente.";
        } else {
            titulo = "Lembrete de Agendamento";
            mensagem = "Você tem um compromisso às " + horario + " para " + servicos + ".";
        }

        // 3. Configuração do Gerenciador e Canal (Android 8.0+)
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        String canalId = "agendamentos_channel";

        // No seu bloco do Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    canalId,
                    "Lembretes de Agendamento",
                    NotificationManager.IMPORTANCE_HIGH // Importância alta é essencial para som
            );

            // Define o som padrão no canal
            android.net.Uri somPadrao = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            channel.setSound(somPadrao, null); // O segundo parâmetro é o AudioAttributes (null usa o padrão)

            channel.setDescription("Notificações enviadas antes do horário do serviço");
            channel.enableLights(true);
            channel.setLightColor(Color.RED);
            channel.enableVibration(true);

            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }

        // 4. Intent para abrir o app ao clicar na notificação
        Intent intentAbrir = new Intent(context, PrincipalActivityNew.class);
        intentAbrir.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                (int) System.currentTimeMillis(),
                intentAbrir,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // 5. Construção da Notificação
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, canalId)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm) // Ícone de alarme
                .setContentTitle(titulo)
                .setContentText(mensagem)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(mensagem)) // Expande a mensagem
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
                .setAutoCancel(true)
                .setContentIntent(pendingIntent) // Abre o app ao clicar
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC); // Aparece na tela de bloqueio

        // 6. Exibir a notificação com ID único
        if (notificationManager != null) {
            int uniqueId = (int) System.currentTimeMillis();
            notificationManager.notify(uniqueId, builder.build());
        }
    }
}