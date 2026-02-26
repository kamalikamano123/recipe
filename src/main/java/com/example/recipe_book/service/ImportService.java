package com.example.recipe_book.service;

import com.example.recipe_book.dto.RecipeDto;
import com.example.recipe_book.entity.Recipe;
import com.example.recipe_book.mapper.RecipeMapper;
import com.example.recipe_book.repository.RecipeRepository;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@Service
public class ImportService {

    private final RecipeRepository recipeRepository;
    private final RecipeMapper recipeMapper;
    private final ObjectMapper objectMapper;

    private static final int BATCH_SIZE = 500;

    public ImportService(RecipeRepository recipeRepository,
                         RecipeMapper recipeMapper,
                         ObjectMapper objectMapper) {
        this.recipeRepository = recipeRepository;
        this.recipeMapper = recipeMapper;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public String importFromFile() throws Exception {


        InputStream inputStream = getClass()
                .getClassLoader()
                .getResourceAsStream("US_recipes_null.json");

        if (inputStream == null) {
            return " File not found in resources folder!";
        }

        System.out.println(" Reading JSON file from resources...");

        JsonParser parser = objectMapper.getFactory().createParser(inputStream);

        List<Recipe> batch = new ArrayList<>();
        int totalSaved = 0;

        if (parser.nextToken() == JsonToken.START_OBJECT) {

            while (parser.nextToken() != JsonToken.END_OBJECT) {

                parser.nextToken(); 

                RecipeDto dto = objectMapper.readValue(parser, RecipeDto.class);

                if (dto == null) continue;

                Recipe entity = recipeMapper.toEntity(dto);

                if (entity == null) continue;

                batch.add(entity);

                if (batch.size() >= BATCH_SIZE) {
                    recipeRepository.saveAll(batch);
                    totalSaved += batch.size();
                    System.out.println("Saved: " + totalSaved + " records");
                    batch.clear();
                }
            }
        }

        // Save remaining
        if (!batch.isEmpty()) {
            recipeRepository.saveAll(batch);
            totalSaved += batch.size();
        }

        parser.close();

        System.out.println("🎉 Total records saved: " + totalSaved);

        return "Data imported successfully. Total records saved: " + totalSaved;
    }
}