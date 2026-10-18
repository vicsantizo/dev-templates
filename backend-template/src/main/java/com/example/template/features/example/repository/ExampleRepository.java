package com.example.template.features.example.repository;

import com.example.template.features.example.entity.Example;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ExampleRepository extends MongoRepository<Example, String> {}
