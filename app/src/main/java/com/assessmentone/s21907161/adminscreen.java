package com.assessmentone.s21907161;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class adminscreen extends AppCompatActivity {

    private Spinner titleSpinner;
    private TextView selectedTitleText;
    private Button cancelbtn;
    private Button savebtn;
    private EditText nameInp, surnameInp, phoneInp, smsInp;

    private appdatabase db;
    private ExecutorService executor;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_adminscreen2);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // init DB + executor
        db = appdatabase.getDatabase(this);
        executor = Executors.newSingleThreadExecutor();

        // find views (IDs must match your layout)
        nameInp = findViewById(R.id.nametxt);
        surnameInp = findViewById(R.id.surnameinp);
        phoneInp = findViewById(R.id.emgncytxtph);
        smsInp = findViewById(R.id.smstxt);

        titleSpinner = findViewById(R.id.titleSpinner);
        selectedTitleText = findViewById(R.id.selectedTitleText);

        //list of titles
        String[] titles = {"None", "Mr", "Mrs", "Miss", "Ms"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, titles);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        titleSpinner.setAdapter(adapter);

        titleSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            //when an item is selected
            @Override
            public void onItemSelected(AdapterView<?> parentView, View selectedItemView, int position, long id) {
                String selectedTitle = parentView.getItemAtPosition(position).toString();
                selectedTitleText.setText("Selected: " + selectedTitle);
            }
            //when nothing is selected
            @Override
            public void onNothingSelected(AdapterView<?> adapterView) {
                selectedTitleText.setText("Selected: None");
            }
        });;

        //cancel returnbtn takes you back to main screen and head back to main screen
        cancelbtn = findViewById(R.id.cancelbtn);
        cancelbtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        //save returnbtn saves to database
        savebtn = findViewById(R.id.savebtn);
        savebtn.setOnClickListener(v -> {
            final String title = titleSpinner.getSelectedItem().toString();
            final String name = nameInp.getText().toString();
            final String surname = surnameInp.getText().toString();
            final String phone = phoneInp.getText().toString();
            final String sms = smsInp.getText().toString();

            if (title.isEmpty() || name.isEmpty() || surname.isEmpty() || phone.isEmpty() || sms.isEmpty()) {
                Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            final emgcontact emgcontact = new emgcontact(title, name, surname, phone, sms);

            // Insert on background thread
            executor.execute(() -> {
                long id = db.emgcontactdao().insert(emgcontact);
                runOnUiThread(() -> {
                    if (id > 0) {
                        Toast.makeText(this, "Saved as emergency contact", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(this, "Error failed to save", Toast.LENGTH_SHORT).show();
                    }
                });
        });

    });
}
}