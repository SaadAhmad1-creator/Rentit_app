package com.example.rentit.ml;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.util.Log;

import org.tensorflow.lite.Interpreter;

import java.io.FileInputStream;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;

public class RevenuePredictor {

    private static final String TAG = "RevenuePredictor";
    private Interpreter tflite;

    public RevenuePredictor(Context context) {
        try {
            MappedByteBuffer modelBuffer = loadModelFile(context);
            if (modelBuffer != null) {
                tflite = new Interpreter(modelBuffer);
                Log.d(TAG, "AI Model loaded successfully.");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error initializing AI Model: " + e.getMessage());
        }
    }

    public void close() {
        if (tflite != null) {
            tflite.close();
            tflite = null;
        }
    }

    public float predict(float[] input) {
        // Updated to match the [1, 1] output of the professional 3-input model
        float[][] output = new float[1][1];
        if (tflite != null) {
            try {
                // Input shape [1, 3] matches the requirements: [Users, Items, Rentals]
                float[][] inputMatrix = new float[1][3];
                inputMatrix[0] = input;
                tflite.run(inputMatrix, output);
                
                return output[0][0];
                
            } catch (Exception e) {
                Log.e(TAG, "Prediction execution error: " + e.getMessage());
            }
        }
        return 0.0f;
    }

    private MappedByteBuffer loadModelFile(Context context) throws Exception {
        try {
            AssetFileDescriptor fileDescriptor = context.getAssets().openFd("revenue_predictor.tflite");
            FileInputStream inputStream = new FileInputStream(fileDescriptor.getFileDescriptor());
            FileChannel fileChannel = inputStream.getChannel();
            return fileChannel.map(
                    FileChannel.MapMode.READ_ONLY,
                    fileDescriptor.getStartOffset(),
                    fileDescriptor.getDeclaredLength()
            );
        } catch (Exception e) {
            Log.e(TAG, "Model file not found: " + e.getMessage());
            return null;
        }
    }
}
