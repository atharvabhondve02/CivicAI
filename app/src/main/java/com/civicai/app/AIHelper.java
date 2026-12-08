package com.civicai.app;

import android.content.Context;
import android.graphics.Bitmap;

import org.tensorflow.lite.DataType;
import org.tensorflow.lite.Interpreter;
import org.tensorflow.lite.Tensor;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AIHelper {

    private Interpreter interpreter;
    private final List<String> labels = new ArrayList<>();

    public AIHelper(Context context) throws Exception {
        loadModel(context);
        loadLabels(context);
    }

    private void loadModel(Context context) throws Exception {

        InputStream input =
                context.getAssets().open("model.tflite");

        ByteArrayOutputStream output =
                new ByteArrayOutputStream();

        byte[] chunk = new byte[4096];
        int count;

        while ((count = input.read(chunk)) != -1) {
            output.write(chunk, 0, count);
        }

        input.close();

        byte[] modelBytes = output.toByteArray();

        ByteBuffer modelBuffer =
                ByteBuffer.allocateDirect(modelBytes.length);

        modelBuffer.order(ByteOrder.nativeOrder());
        modelBuffer.put(modelBytes);
        modelBuffer.rewind();

        interpreter = new Interpreter(modelBuffer);
    }

    private void loadLabels(Context context) throws Exception {

        InputStream input =
                context.getAssets().open("labels.txt");

        byte[] data = new byte[input.available()];
        input.read(data);
        input.close();

        String content = new String(data, "UTF-8");

        for (String line : content.split("\\r?\\n")) {

            line = line.trim();

            if (line.isEmpty()) continue;

            String[] parts = line.split("\\s+", 2);

            if (parts.length == 2) {
                labels.add(parts[1].trim());
            }
        }
    }

    public String predict(Bitmap bitmap) {

        Tensor inputTensor = interpreter.getInputTensor(0);
        Tensor outputTensor = interpreter.getOutputTensor(0);

        int[] shape = inputTensor.shape();

        int height = shape[1];
        int width = shape[2];

        Bitmap resized = Bitmap.createScaledBitmap(
                bitmap, width, height, true
        );

        int[] pixels = new int[width * height];

        resized.getPixels(
                pixels, 0, width, 0, 0, width, height
        );

        ByteBuffer inputBuffer = ByteBuffer.allocateDirect(
                inputTensor.numBytes()
        );

        inputBuffer.order(ByteOrder.nativeOrder());

        DataType inputType = inputTensor.dataType();

        Tensor.QuantizationParams inputParams =
                inputTensor.quantizationParams();

        for (int pixel : pixels) {

            float red =
                    (((pixel >> 16) & 0xFF) / 127.5f) - 1.0f;

            float green =
                    (((pixel >> 8) & 0xFF) / 127.5f) - 1.0f;

            float blue =
                    ((pixel & 0xFF) / 127.5f) - 1.0f;

            if (inputType == DataType.UINT8) {

                float scale = inputParams.getScale();
                int zeroPoint = inputParams.getZeroPoint();

                if (scale <= 0) {
                    throw new IllegalStateException(
                            "Invalid input quantization scale"
                    );
                }

                inputBuffer.put((byte) quantize(
                        red, scale, zeroPoint
                ));

                inputBuffer.put((byte) quantize(
                        green, scale, zeroPoint
                ));

                inputBuffer.put((byte) quantize(
                        blue, scale, zeroPoint
                ));

            } else if (inputType == DataType.FLOAT32) {

                inputBuffer.putFloat(red);
                inputBuffer.putFloat(green);
                inputBuffer.putFloat(blue);

            } else {
                throw new IllegalStateException(
                        "Unsupported input type: " + inputType
                );
            }
        }

        inputBuffer.rewind();

        ByteBuffer outputBuffer = ByteBuffer.allocateDirect(
                outputTensor.numBytes()
        );

        outputBuffer.order(ByteOrder.nativeOrder());

        interpreter.run(inputBuffer, outputBuffer);

        outputBuffer.rewind();

        int outputSize =
                outputTensor.shape()[1];

        int bestIndex = 0;
        float bestScore = -Float.MAX_VALUE;

        DataType outputType = outputTensor.dataType();

        if (outputType == DataType.UINT8) {

            Tensor.QuantizationParams outputParams =
                    outputTensor.quantizationParams();

            float scale = outputParams.getScale();
            int zeroPoint = outputParams.getZeroPoint();

            if (scale <= 0) {
                throw new IllegalStateException(
                        "Invalid output quantization scale"
                );
            }

            for (int i = 0; i < outputSize; i++) {

                int value = outputBuffer.get() & 0xFF;

                float score = (value - zeroPoint) * scale;

                if (score > bestScore) {
                    bestScore = score;
                    bestIndex = i;
                }
            }

        } else if (outputType == DataType.FLOAT32) {

            for (int i = 0; i < outputSize; i++) {

                float score = outputBuffer.getFloat();

                if (score > bestScore) {
                    bestScore = score;
                    bestIndex = i;
                }
            }

        } else {
            throw new IllegalStateException(
                    "Unsupported output type: " + outputType
            );
        }

        if (bestIndex >= labels.size()) {
            return "Prediction unavailable";
        }

        return labels.get(bestIndex).replace("_", " ")
                + " (" + String.format(
                Locale.US, "%.1f%%",
                bestScore * 100
        ) + ")";
    }

    private int quantize(
            float value,
            float scale,
            int zeroPoint
    ) {
        int quantized =
                Math.round(value / scale) + zeroPoint;

        return Math.max(0, Math.min(255, quantized));
    }

    public void close() {
        if (interpreter != null) {
            interpreter.close();
            interpreter = null;
        }
    }
}