package com.busbooking.service;

import com.busbooking.domain.Bus;
import com.busbooking.domain.Enums.Deck;
import com.busbooking.domain.Enums.LayoutType;
import com.busbooking.domain.Seat;

import java.util.ArrayList;
import java.util.List;

/** Builds the seat grid for a bus. A gap in colNo is the aisle. */
final class LayoutGenerator {
    private LayoutGenerator() {}

    static List<Seat> generate(Bus bus) {
        LayoutType type = bus.getLayoutType();
        boolean sleeper = type == LayoutType.SLEEPER_2X1;
        int[] columns = switch (type) {
            case SEATER_2X2 -> new int[]{0, 1, 3, 4};
            case SEATER_2X3 -> new int[]{0, 1, 3, 4, 5};
            case SLEEPER_2X1 -> new int[]{0, 2, 3};
        };
        Deck[] decks = sleeper ? new Deck[]{Deck.LOWER, Deck.UPPER} : new Deck[]{Deck.LOWER};

        List<Seat> result = new ArrayList<>();
        for (Deck deck : decks) {
            for (int row = 0; row < bus.getSeatRows(); row++) {
                for (int i = 0; i < columns.length; i++) {
                    String number = (sleeper ? deck.name().substring(0, 1) : "")
                            + (row + 1) + String.valueOf((char) ('A' + i));
                    result.add(new Seat(bus, number, deck, row, columns[i], sleeper));
                }
            }
        }
        return result;
    }
}
