package org.example.contentManager.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class UpsertResult<T> {
    private final T data;
    private final boolean created;
}
