package com.example.rentit.ui.marketplace;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.rentit.R;
import com.example.rentit.data.AppDatabase;
import com.example.rentit.data.ChatEntity;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;
import java.util.List;

public class ChatActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private ChatAdapter adapter;
    private EditText input;
    private String currentUser, targetUser;
    private String myPhoto;
    private DatabaseReference chatRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        SharedPreferences prefs = getSharedPreferences("RentItPrefs", MODE_PRIVATE);
        currentUser = prefs.getString("userEmail", "");
        myPhoto = prefs.getString("userPhoto", "");
        if (myPhoto.isEmpty()) myPhoto = prefs.getString("profilePic_" + currentUser, "");
        
        targetUser = getIntent().getStringExtra("targetUser");
        
        // Use a unique chat ID based on the two users (sorted to be consistent)
        String chatId = getChatId(currentUser, targetUser);
        chatRef = FirebaseDatabase.getInstance().getReference("chats").child(chatId);

        recyclerView = findViewById(R.id.chatRecyclerView);
        input = findViewById(R.id.chatInput);
        
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ChatAdapter(new ArrayList<>(), currentUser, myPhoto);
        recyclerView.setAdapter(adapter);

        findViewById(R.id.btnSendMessage).setOnClickListener(v -> sendMessage());
        listenForMessages();
    }

    private String getChatId(String u1, String u2) {
        if (u1 == null) u1 = "unknown";
        if (u2 == null) u2 = "unknown";
        u1 = u1.replace(".", "_");
        u2 = u2.replace(".", "_");
        return u1.compareTo(u2) < 0 ? u1 + "_" + u2 : u2 + "_" + u1;
    }

    private void listenForMessages() {
        chatRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<ChatEntity> msgs = new ArrayList<>();
                for (DataSnapshot data : snapshot.getChildren()) {
                    ChatEntity msg = new ChatEntity();
                    msg.senderEmail = data.child("senderEmail").getValue(String.class);
                    msg.receiverEmail = data.child("receiverEmail").getValue(String.class);
                    msg.message = data.child("message").getValue(String.class);
                    Long ts = data.child("timestamp").getValue(Long.class);
                    msg.timestamp = (ts != null) ? ts : 0;
                    msgs.add(msg);
                }
                adapter.updateList(msgs);
                if (msgs.size() > 0) recyclerView.scrollToPosition(msgs.size() - 1);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void sendMessage() {
        String txt = input.getText().toString().trim();
        if(!txt.isEmpty()) {
            ChatEntity msg = new ChatEntity();
            msg.senderEmail = currentUser;
            msg.receiverEmail = targetUser;
            msg.message = txt;
            msg.timestamp = System.currentTimeMillis();
            
            chatRef.push().setValue(msg);
            input.setText("");
        }
    }

    private static class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.ViewHolder> {
        private List<ChatEntity> list;
        private String current;
        private String currentPhoto;

        public ChatAdapter(List<ChatEntity> list, String current, String currentPhoto) { 
            this.list = list; 
            this.current = current; 
            this.currentPhoto = currentPhoto;
        }
        
        public void updateList(List<ChatEntity> newList) { this.list = newList; notifyDataSetChanged(); }

        @NonNull @Override public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_message, parent, false);
            return new ViewHolder(v);
        }

        @Override public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            ChatEntity m = list.get(position);
            holder.text.setText(m.message);
            holder.senderName.setVisibility(View.GONE); 

            if (m.senderEmail != null && m.senderEmail.equals(current)) {
                if (currentPhoto != null && !currentPhoto.isEmpty()) {
                    Glide.with(holder.itemView.getContext()).load(currentPhoto).circleCrop().into(holder.img);
                } else {
                    holder.img.setImageResource(android.R.drawable.ic_menu_myplaces);
                }
            } else {
                holder.img.setImageResource(android.R.drawable.ic_menu_myplaces);
            }
        }

        @Override public int getItemCount() { return list != null ? list.size() : 0; }
        class ViewHolder extends RecyclerView.ViewHolder { 
            TextView text, senderName; 
            ImageView img; 
            public ViewHolder(View v) { 
                super(v); 
                text = v.findViewById(R.id.chatText); 
                senderName = v.findViewById(R.id.chatSenderName);
                img = v.findViewById(R.id.chatProfileImage);
            } 
        }
    }
}
