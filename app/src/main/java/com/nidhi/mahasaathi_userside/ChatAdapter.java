package com.nidhi.mahasaathi_userside;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ChatAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int VIEW_USER = 1;
    private static final int VIEW_BOT = 2;
    private static final int VIEW_CARD = 3;

    private final List<Message> items;
    private final Context ctx;

    public ChatAdapter(Context ctx, List<Message> items) {
        this.ctx = ctx;
        this.items = items;
    }

    @Override
    public int getItemViewType(int position) {
        Message m = items.get(position);

        if (m.type == Message.Type.USER) return VIEW_USER;
        if (m.type == Message.Type.CARD) return VIEW_CARD;

        return VIEW_BOT; // default → bot bubble
    }

    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {

        LayoutInflater inflater = LayoutInflater.from(parent.getContext());

        if (viewType == VIEW_USER) {
            View v = inflater.inflate(R.layout.item_message_user, parent, false);
            return new UserVH(v);
        }

        if (viewType == VIEW_CARD) {
            View v = inflater.inflate(R.layout.item_message_card, parent, false);
            return new CardVH(v);
        }

        // BOT message
        View v = inflater.inflate(R.layout.item_message_bot, parent, false);
        return new BotVH(v);
    }

    @Override
    public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {

        Message m = items.get(position);

        // USER message bubble
        if (holder instanceof UserVH) {
            ((UserVH) holder).tvUser.setText(m.text);
        }

        // BOT simple bubble
        else if (holder instanceof BotVH) {
            ((BotVH) holder).tvBot.setText(m.text);
        }

        // RICH CARD (intent cards)
        else if (holder instanceof CardVH) {
            CardVH vh = (CardVH) holder;

            vh.cardTitle.setText(m.cardTitle);
            vh.cardSubtitle.setText(m.cardSubtitle);

            if (m.cardActionUri == null) {
                vh.btnAction.setVisibility(View.GONE);
            } else {
                vh.btnAction.setVisibility(View.VISIBLE);
                vh.btnAction.setOnClickListener(v -> {
                    Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(m.cardActionUri));
                    ctx.startActivity(i);
                });

            }
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    // ------------------------
    //     View Holders
    // ------------------------

    static class UserVH extends RecyclerView.ViewHolder {
        TextView tvUser;
        public UserVH(View v) {
            super(v);
            tvUser = v.findViewById(R.id.tvUserText);
        }
    }

    static class BotVH extends RecyclerView.ViewHolder {
        TextView tvBot;
        public BotVH(View v) {
            super(v);
            tvBot = v.findViewById(R.id.tvBotText);
        }
    }

    static class CardVH extends RecyclerView.ViewHolder {
        TextView cardTitle, cardSubtitle,btnAction;

        public CardVH(View v) {
            super(v);
            cardTitle = v.findViewById(R.id.cardTitle);
            cardSubtitle = v.findViewById(R.id.cardSubtitle);
            btnAction = v.findViewById(R.id.btnCardAction);
        }
    }
}
