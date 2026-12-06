package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * ARG-PLAY-4 (D71 Q3): a country's own money ({@code countries.json} {@code currencySymbol}, {@code currencyCode},
 * {@code currencyPerPound}, {@code goldPerPound}). A country without one keeps pounds sterling, the engine's unit.
 *
 * @param symbol       written before the amount, "$"
 * @param code         written after it, "m$n" (pesos moneda nacional)
 * @param perPound     the fixed era rate: units of this money per engine pound (display only, placeholder D30)
 * @param goldPerPound gold units that make a pound sterling (5.04 gold pesos); the £ comparison line divides by it
 *                     times the dated gold premium; null when the money is gold itself
 */
public record Currency(String symbol, String code, BigDecimal perPound, BigDecimal goldPerPound) implements Serializable {
}
