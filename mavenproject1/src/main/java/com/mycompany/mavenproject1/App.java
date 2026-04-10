package com.mycompany.mavenproject1;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.*;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

public class App extends Application {

    private static SecretKeySpec secretKey;
    private static final String FILE_NAME = "vault.txt";

    // Generate AES Key
    public static void setKey(String myKey) {
        try {
            byte[] key = myKey.getBytes("UTF-8");
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            key = sha.digest(key);
            key = Arrays.copyOf(key, 16);
            secretKey = new SecretKeySpec(key, "AES");
        } catch (Exception e) {
            showAlert("Error", "Key generation failed!");
        }
    }

    // Encrypt
    public static String encrypt(String strToEncrypt) {
        try {
            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");

            byte[] iv = new byte[16];
            new SecureRandom().nextBytes(iv);

            IvParameterSpec ivspec = new IvParameterSpec(iv);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, ivspec);

            byte[] encrypted = cipher.doFinal(strToEncrypt.getBytes("UTF-8"));

            byte[] combined = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(encrypted, 0, combined, iv.length, encrypted.length);

            return Base64.getEncoder().encodeToString(combined);

        } catch (Exception e) {
            return "Error";
        }
    }

    // Decrypt
    public static String decrypt(String strToDecrypt) {
        try {
            byte[] combined = Base64.getDecoder().decode(strToDecrypt);

            byte[] iv = Arrays.copyOfRange(combined, 0, 16);
            byte[] encrypted = Arrays.copyOfRange(combined, 16, combined.length);

            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            cipher.init(Cipher.DECRYPT_MODE, secretKey, new IvParameterSpec(iv));

            return new String(cipher.doFinal(encrypted));

        } catch (Exception e) {
            return "Error (Wrong Password?)";
        }
    }

    // Save Data
    public static void saveData(String data) {
        try (FileWriter fw = new FileWriter(FILE_NAME, true)) {
            fw.write(encrypt(data) + "\n");
        } catch (IOException e) {
            showAlert("Error", "Failed to save data!");
        }
    }

    // Read Data
    public static String readData() {
        StringBuilder output = new StringBuilder();

        File file = new File(FILE_NAME);
        if (!file.exists()) return "No data found.";

        try (BufferedReader br = new BufferedReader(new FileReader(FILE_NAME))) {
            String line;
            while ((line = br.readLine()) != null) {
                output.append(decrypt(line)).append("\n");
            }
        } catch (IOException e) {
            return "Error reading file.";
        }

        return output.toString();
    }

    // Alert Helper
    private static void showAlert(String title, String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setContentText(msg);
        alert.showAndWait();
    }

    @Override
    public void start(Stage primaryStage) {

        // 🔐 Login UI
        Label label = new Label("Master Password:");
        PasswordField passwordField = new PasswordField();
        Button loginBtn = new Button("Login");

        VBox loginLayout = new VBox(10, label, passwordField, loginBtn);
        loginLayout.setPadding(new Insets(20));

        Scene loginScene = new Scene(loginLayout, 300, 150);
        primaryStage.setTitle("Vault Login");
        primaryStage.setScene(loginScene);
        primaryStage.show();

        loginBtn.setOnAction(e -> {
            String password = passwordField.getText();

            if (password.isEmpty()) {
                showAlert("Error", "Enter password!");
                return;
            }

            setKey(password);

            // 🏠 Main UI
            Label siteLabel = new Label("Site:");
            TextField siteField = new TextField();

            Label userLabel = new Label("Username:");
            TextField userField = new TextField();

            Label passLabel = new Label("Password:");
            PasswordField passField = new PasswordField();

            Button saveBtn = new Button("Save");
            Button viewBtn = new Button("View");

            TextArea outputArea = new TextArea();
            outputArea.setEditable(false);

            saveBtn.setOnAction(ev -> {
                String data = siteField.getText() + ", " +
                        userField.getText() + ", " +
                        passField.getText();

                saveData(data);
                showAlert("Success", "Saved!");

                siteField.clear();
                userField.clear();
                passField.clear();
            });

            viewBtn.setOnAction(ev -> {
                outputArea.setText(readData());
            });

            VBox mainLayout = new VBox(10,
                    siteLabel, siteField,
                    userLabel, userField,
                    passLabel, passField,
                    saveBtn, viewBtn,
                    outputArea);

            mainLayout.setPadding(new Insets(15));

            Scene mainScene = new Scene(mainLayout, 400, 450);
            primaryStage.setTitle("Password Vault");
            primaryStage.setScene(mainScene);
        });
    }

    public static void main(String[] args) {
        launch(args);
    }
}