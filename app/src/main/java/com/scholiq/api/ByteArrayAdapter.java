package com.scholiq.api;

import android.os.Build;

import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;

import java.util.Base64;

// Serializer and Deserializer for byte[]
public class ByteArrayAdapter implements JsonSerializer<byte[]>, JsonDeserializer<byte[]> {

    @Override
    public JsonElement serialize(byte[] src, java.lang.reflect.Type typeOfSrc, com.google.gson.JsonSerializationContext context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return new JsonPrimitive(Base64.getEncoder().encodeToString(src)); // Convert byte[] to Base64 String
        }
        return null;
    }

    @Override
    public byte[] deserialize(JsonElement json, java.lang.reflect.Type typeOfT, com.google.gson.JsonDeserializationContext context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return Base64.getDecoder().decode(json.getAsString()); // Convert Base64 String to byte[]
        }
        return null;
    }
}
