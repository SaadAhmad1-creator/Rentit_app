package com.example.rentit.ui.marketplace;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.rentit.R;
import com.example.rentit.data.ChatEntity;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ChatListActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private ChatListAdapter adapter;
    private String currentUser;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_list);

        currentUser = getSharedPreferences("RentItPrefs", MODE_PRIVATE).getString("userEmail", "");
        mDatabase = FirebaseDatabase.getInstance().getReference("chats");

        recyclerView = findViewById(R.id.chatListRecycler);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        
        adapter = new ChatListAdapter(new ArrayList<>());
        recyclerView.setAdapter(adapter);

        findViewById(R.id.btnBackChatList).setOnClickListener(v -> finish());
        
        loadConversations();
    }

    private void loadConversations() {
        // We listen to the entire 'chats' node and find conversations where currentUser is involved
        mDatabase.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Map<String, ChatEntity> latestMessages = new HashMap<>();
                
                for (DataSnapshot chatSnapshot : snapshot.getChildren()) {
                    String chatId = chatSnapshot.getKey();
                    if (chatId != null && chatId.contains(currentUser.replace(".", "_"))) {
                        // This chat involves the current user
                        ChatEntity lastMsg = null;
                        for (DataSnapshot msgSnapshot : chatSnapshot.getChildren()) {
                            ChatEntity m = new ChatEntity();
                            m.senderEmail = msgSnapshot.child("senderEmail").getValue(String.class);
                            m.receiverEmail = msgSnapshot.child("receiverEmail").getValue(String.class);
                            m.message = msgSnapshot.child("message").getValue(String.class);
                            Long ts = msgSnapshot.child("timestamp").getValue(Long.class);
                            m.timestamp = (ts != null) ? ts : 0;
                            lastMsg = m;
                        }
                        
                        if (lastMsg != null) {
                            String otherUser = lastMsg.senderEmail.equals(currentUser) ? lastMsg.receiverEmail : lastMsg.senderEmail;
                            latestMessages.put(otherUser, lastMsg);
                        }
                    }
                }
                
                List<ChatEntity> displayList = new ArrayList<>(latestMessages.values());
                // Sort by timestamp descending
                Collections.sort(displayList, (o1, o2) -> Long.compare(o2.timestamp, o1.timestamp));
                
                adapter.updateList(displayList);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private class ChatListAdapter extends RecyclerView.Adapter<ChatListAdapter.ViewHolder> {
        private List<ChatEntity> list;
        public ChatListAdapter(List<ChatEntity> list) { this.list = list; }
        public void updateList(List<ChatEntity> newList) { this.list = newList; notifyDataSetChanged(); }

        @NonNull @Override public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_2, parent, false));
        }

        @Override public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            ChatEntity m = list.get(position);
            String otherUser = m.senderEmail.equals(currentUser) ? m.receiverEmail : m.senderEmail;
            
            holder.text1.setText(otherUser);
            holder.text1.setTextColor(0xFFFFFFFF);
            
            String date = new SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(new Date(m.timestamp));
            holder.text2.setText(m.message + " • " + date);
            holder.text2.setTextColor(0xFF94a3b8);

            holder.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(ChatListActivity.this, ChatActivity.class);
                intent.putExtra("targetUser", otherUser);
                startActivity(intent);
            });
        }

        @Override public int getItemCount() { return list.size(); }
        class ViewHolder extends RecyclerView.ViewHolder {
            TextView text1, text2;
            public ViewHolder(View v) { super(v); text1 = v.findViewById(android.R.id.text1); text2 = v.findViewById(android.R.id.text2); }
        }
    }
}
