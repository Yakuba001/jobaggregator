package com.jobaggregator.output;

import com.jobaggregator.model.mapper.ConverterDto;

import java.io.PrintStream;

public final class ConsolePrinter {

    private ConsolePrinter() {
        throw new UnsupportedOperationException("Utility class");
    }

    public static void print(Object data) {
        System.setOut(new PrintStream(System.out, true, java.nio.charset.StandardCharsets.UTF_8));
        System.out.println(ConverterDto.toString(data));
    }
}
