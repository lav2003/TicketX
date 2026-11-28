
package com.ticketx.ticket;

import com.ticketx.booking.Booking;
import com.ticketx.booking.BookingItem;
import lombok.RequiredArgsConstructor;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TicketPdfService {

    private final QrCodeService qrCodeService;

    private static final float PAGE_W = PDRectangle.A5.getHeight();
    private static final float PAGE_H = PDRectangle.A5.getWidth();

    private static final Color RED = new Color(220, 38, 38);
    private static final Color DARK = new Color(17, 24, 39);
    private static final Color GRAY = new Color(107, 114, 128);

    private static final DateTimeFormatter DT_FMT =
            DateTimeFormatter.ofPattern("EEE, dd MMM yyyy 'at' hh:mm a");

    public byte[] generate(Booking booking) throws IOException {

        List<BookingItem> items = booking.getItems();

        String seatLabels = items.stream()
                .map(i -> i.getShowSeat().getSeatLabel())
                .sorted()
                .collect(Collectors.joining(", "));

        String showInfo = items.isEmpty() ? "Show" :
                items.get(0).getShowSeat().getShow().getMovie().getTitle();

        String venue = items.isEmpty() ? "" :
                items.get(0).getShowSeat().getShow().getVenue().getName();

        String showTime = items.isEmpty() ? "" :
                items.get(0).getShowSeat().getShow()
                        .getShowTime().format(DT_FMT);

        // QR content
        String qrContent = "TICKETX:%d:%s".formatted(
                booking.getId(), seatLabels
        );

        byte[] qrPng = qrCodeService.generatePng(qrContent);

        try (PDDocument doc = new PDDocument()) {

            PDPage page = new PDPage(
                    new PDRectangle(PAGE_W, PAGE_H)
            );

            doc.addPage(page);

            try (PDPageContentStream cs =
                         new PDPageContentStream(doc, page)) {

                // Header background
                cs.setNonStrokingColor(RED);
                cs.addRect(0, PAGE_H - 70, PAGE_W, 70);
                cs.fill();

                // Header title
                cs.beginText();
                cs.setNonStrokingColor(Color.WHITE);
                cs.setFont(
                        new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD),
                        22
                );
                cs.newLineAtOffset(20, PAGE_H - 46);
                cs.showText("TicketX AI  -  E-Ticket");
                cs.endText();

                // Body background
                cs.setNonStrokingColor(DARK);
                cs.addRect(0, 0, PAGE_W, PAGE_H - 70);
                cs.fill();

                // Movie title
                cs.beginText();
                cs.setNonStrokingColor(Color.WHITE);
                cs.setFont(
                        new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD),
                        18
                );
                cs.newLineAtOffset(20, PAGE_H - 100);
                cs.showText(truncate(showInfo, 40));
                cs.endText();

                // Booking details
                float y = PAGE_H - 130;
                float labelX = 20;
                float valueX = 130;
                float lineH = 22;

                Object[][] rows = {
                        {"Venue", venue},
                        {"Show", showTime},
                        {"Seats", seatLabels},
                        {"Amount", "INR " + booking.getTotalAmount()},
                        {"Status", booking.getStatus().name()}
                };

                for (Object[] row : rows) {

                    // Label
                    cs.beginText();
                    cs.setNonStrokingColor(GRAY);
                    cs.setFont(
                            new PDType1Font(Standard14Fonts.FontName.HELVETICA),
                            10
                    );
                    cs.newLineAtOffset(labelX, y);
                    cs.showText((String) row[0]);
                    cs.endText();

                    // Value
                    cs.beginText();
                    cs.setNonStrokingColor(Color.WHITE);
                    cs.setFont(
                            new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD),
                            10
                    );
                    cs.newLineAtOffset(valueX, y);
                    cs.showText(truncate((String) row[1], 45));
                    cs.endText();

                    y -= lineH;
                }

                // QR Code
                float qrSize = 140;
                float qrX = PAGE_W - qrSize - 20;
                float qrY = PAGE_H - 70 - qrSize - 10;

                PDImageXObject qrImage =
                        PDImageXObject.createFromByteArray(
                                doc, qrPng, "qr"
                        );

                cs.drawImage(qrImage, qrX, qrY, qrSize, qrSize);

                // QR label
                cs.beginText();
                cs.setNonStrokingColor(GRAY);
                cs.setFont(
                        new PDType1Font(Standard14Fonts.FontName.HELVETICA),
                        8
                );
                cs.newLineAtOffset(qrX + 25, qrY - 14);
                cs.showText("Show this QR at entry");
                cs.endText();

                // Footer line
                cs.setStrokingColor(new Color(55, 65, 81));
                cs.moveTo(20, 30);
                cs.lineTo(PAGE_W - 20, 30);
                cs.stroke();

                // Footer text
                cs.beginText();
                cs.setNonStrokingColor(GRAY);
                cs.setFont(
                        new PDType1Font(Standard14Fonts.FontName.HELVETICA),
                        9
                );
                cs.newLineAtOffset(20, 16);
                cs.showText(
                        "Booking ID: #" + booking.getId()
                                + "   |   ticketx.ai"
                                + "   |   Valid for one entry only"
                );
                cs.endText();
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            doc.save(out);

            return out.toByteArray();
        }
    }

    private String truncate(String s, int max) {
        if (s == null) {
            return "";
        }

        return s.length() <= max
                ? s
                : s.substring(0, max - 1) + "...";
    }
}
