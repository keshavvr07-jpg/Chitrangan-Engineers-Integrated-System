package com.fabrication.service;

import com.fabrication.entity.CostType;
import com.fabrication.entity.Quotation;
import com.fabrication.entity.QuotationItem;
import com.fabrication.exception.BadRequestException;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** All money maths for a quotation, in BigDecimal, rounded half-up to 2 decimals. The server is the only source of totals. */
public final class QuotationCalculator {
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private QuotationCalculator() {}

    public static void compute(Quotation q) {
        BigDecimal material = BigDecimal.ZERO;
        BigDecimal labour = BigDecimal.ZERO;
        for (QuotationItem i : q.getItems()) {
            BigDecimal amount = i.getQuantity().multiply(i.getUnitRate()).setScale(2, RoundingMode.HALF_UP);
            i.setAmount(amount);
            if (i.getCostType() == CostType.LABOUR) labour = labour.add(amount); else material = material.add(amount);
        }
        BigDecimal subtotal = material.add(labour)
                .add(nz(q.getTransportation())).add(nz(q.getInstallation())).add(nz(q.getOtherCharges()))
                .subtract(nz(q.getDiscount()));
        if (subtotal.signum() < 0) throw new BadRequestException("The discount cannot be larger than the total of all charges.");
        BigDecimal gst = subtotal.multiply(nz(q.getGstPercent())).divide(HUNDRED, 2, RoundingMode.HALF_UP);
        q.setMaterialCost(material.setScale(2, RoundingMode.HALF_UP));
        q.setLabourCost(labour.setScale(2, RoundingMode.HALF_UP));
        q.setSubtotal(subtotal.setScale(2, RoundingMode.HALF_UP));
        q.setGstAmount(gst);
        q.setTotal(subtotal.add(gst).setScale(2, RoundingMode.HALF_UP));
    }

    private static BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }
}
