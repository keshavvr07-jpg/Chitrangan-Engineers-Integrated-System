package com.fabrication;

import com.fabrication.entity.CostType;
import com.fabrication.entity.Quotation;
import com.fabrication.entity.QuotationItem;
import com.fabrication.exception.BadRequestException;
import com.fabrication.service.QuotationCalculator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class QuotationCalculatorTest {

    private static QuotationItem item(CostType type, String qty, String rate) {
        QuotationItem i = new QuotationItem();
        i.setCostType(type);
        i.setDescription("x");
        i.setQuantity(new BigDecimal(qty));
        i.setUnitRate(new BigDecimal(rate));
        return i;
    }

    private static Quotation quote(String transport, String discount, String gst, QuotationItem... items) {
        Quotation q = new Quotation();
        for (QuotationItem i : items) q.getItems().add(i);
        q.setTransportation(new BigDecimal(transport));
        q.setDiscount(new BigDecimal(discount));
        q.setGstPercent(new BigDecimal(gst));
        return q;
    }

    @Test
    void computesMaterialLabourSubtotalGstAndTotal() {
        Quotation q = quote("500", "100", "18", item(CostType.MATERIAL, "10", "100"), item(CostType.LABOUR, "1", "2000"));
        QuotationCalculator.compute(q);
        assertEquals(new BigDecimal("1000.00"), q.getMaterialCost());
        assertEquals(new BigDecimal("2000.00"), q.getLabourCost());
        assertEquals(new BigDecimal("3400.00"), q.getSubtotal());
        assertEquals(new BigDecimal("612.00"), q.getGstAmount());
        assertEquals(new BigDecimal("4012.00"), q.getTotal());
    }

    @Test
    void roundsLineAmountsHalfUpToTwoDecimals() {
        Quotation q = quote("0", "0", "0", item(CostType.MATERIAL, "3", "33.335"));
        QuotationCalculator.compute(q);
        assertEquals(new BigDecimal("100.01"), q.getItems().get(0).getAmount());
        assertEquals(new BigDecimal("100.01"), q.getTotal());
    }

    @Test
    void zeroGstMeansTotalEqualsSubtotal() {
        Quotation q = quote("0", "0", "0", item(CostType.LABOUR, "2", "250.50"));
        QuotationCalculator.compute(q);
        assertEquals(q.getSubtotal(), q.getTotal());
        assertEquals(new BigDecimal("501.00"), q.getTotal());
    }

    @Test
    void discountLargerThanChargesIsRejected() {
        Quotation q = quote("0", "5000", "18", item(CostType.MATERIAL, "1", "100"));
        assertThrows(BadRequestException.class, () -> QuotationCalculator.compute(q));
    }
}
