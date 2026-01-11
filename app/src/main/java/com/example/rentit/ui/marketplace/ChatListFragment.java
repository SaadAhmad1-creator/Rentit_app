package com.example.rentit.ui.marketplace;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.rentit.R;
import com.example.rentit.data.AppDatabase;
import com.example.rentit.data.ChatEntity;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ChatListFragment extends Fragment {

    private RecyclerView recyclerView;
    private ChatListAdapter adapter;
    private AppDatabase db;
    private String currentUser;
    private SharedPreferences prefs;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.activity_chat_list, container, false);
        db = AppDatabase.getDatabase(requireContext());
        prefs = requireActivity().getSharedPreferences("RentItPrefs", Context.MODE_PRIVATE);
        currentUser = prefs.getString("userEmail", "");

        recyclerView = view.findViewById(R.id.chatListRecycler);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        
        adapter = new ChatListAdapter(new ArrayList<>());
        recyclerView.setAdapter(adapter);

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadConversations();
    }

    private void loadConversations() {
        new Thread(() -> {
            List<ChatEntity> allMessages = db.appDao().getMessagesForUser(currentUser);
            List<ChatEntity> conversations = filterLatestMessages(allMessages);
            if(isAdded()) {
                requireActivity().runOnUiThread(() -> adapter.updateList(conversations));
            }
        }).start();
    }

    private List<ChatEntity> filterLatestMessages(List<ChatEntity> all) {
        List<ChatEntity> result = new ArrayList<>();
        Set<String> seenUsers = new HashSet<>();
        for (ChatEntity m : all) {
            String otherUser = m.senderEmail.equals(currentUser) ? m.receiverEmail : m.senderEmail;
            if (otherUser != null && !seenUsers.contains(otherUser)) {
                result.add(m);
                seenUsers.add(otherUser);
            }
        }
        return result;
    }

    private class ChatListAdapter extends RecyclerView.Adapter<ChatListAdapter.ViewHolder> {
        private List<ChatEntity> list;
        public ChatListAdapter(List<ChatEntity> list) { this.list = list; }
        public void updateList(List<ChatEntity> newList) { this.list = newList; notifyDataSetChanged(); }

        @NonNull @Override public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.chat_list_item, parent, false));
        }

        @Override public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            ChatEntity m = list.get(position);
            String otherUser = m.senderEmail.equals(currentUser) ? m.receiverEmail : m.senderEmail;
            
            holder.name.setText(otherUser);
            
            // PROFILE PICTURE LOGIC: Fetch from shared prefs using the email key we created
            String userPic = prefs.getString("profilePic_" + otherUser, "");
            if(!userPic.isEmpty()) {
                holder.image.setImageURI(Uri.parse(userPic));
                holder.image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            } else {
                holder.image.setImageResource(android.R.drawable.ic_menu_myplaces);
            }
            
            String date = new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(new Date(m.timestamp));
            holder.time.setText(date);
            holder.lastMsg.setText(m.message);

            holder.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(getActivity(), ChatActivity.class);
                intent.putExtra("targetUser", otherUser);
                startActivity(intent);
            });

            // DELETE CONVERSATION LOGIC (Long Press)
            holder.itemView.setOnLongClickListener(v -> {
                new AlertDialog.Builder(getContext())
                    .setTitle("Delete Chat")
                    .setMessage("Delete conversation with " + otherUser + "?")
                    .setPositiveButton("Delete", (d, w) -> {
                        new Thread(() -> {
                            db.appDao().deleteConversation(currentUser, otherUser);
                            loadConversations();
                        }).start();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
                return true;
            });
        }

        @Override public int getItemCount() { return list.size(); }
        class ViewHolder extends RecyclerView.ViewHolder {
            TextView name, lastMsg, time;
            ImageView image;
            public ViewHolder(View v) { super(v); 
                name = v.findViewById(R.id.chatListUserName);
                lastMsg = v.findViewById(R.id.chatListLastMsg);
                time = v.findViewById(R.id.chatListTime);
                image = v.findViewById(R.id.chatListUserImg);
            }
        }
    }
}
