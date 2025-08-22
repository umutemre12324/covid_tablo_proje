package com.covid.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.HeadlessException;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import org.jdatepicker.impl.DateComponentFormatter;
import org.jdatepicker.impl.JDatePanelImpl;
import org.jdatepicker.impl.JDatePickerImpl;
import org.jdatepicker.impl.UtilDateModel;

import com.covid.model.CountryData;
import com.covid.model.EmailService;
import com.covid.model.LoggerService;
import com.covid.model.ReportService;
import com.covid.view.CompireGrafik.CovidData;





public class DashboardUI {

   @SuppressWarnings("CallToPrintStackTrace")
public static void launchDashboard() {
    SwingUtilities.invokeLater(() -> {
        JFrame frame = new JFrame("COVID-19 Dashboard");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(600, 450);
       
        frame.setLayout(new GridLayout(9, 1, 10, 10)); 
        
        
        JPanel bottomPanel = new JPanel(new BorderLayout());


        
            
 
        JButton case1Button = new JButton("Günlük Vaka Analizi PDF rapor");
        JButton case2Button = new JButton("Günlük Vaka Analizi Grafik");
        JButton case3Button = new JButton("Total Grafik");
        JButton case4Button = new JButton("Log Kayıtlarını Göster");
        
        JButton continueButton = new JButton("Devam");
               
            
        
        bottomPanel.add(continueButton, BorderLayout.WEST);
        
        JButton exitButton = new JButton("Çıkış");
        bottomPanel.add(exitButton, BorderLayout.EAST);
       
        JLabel statusLabel = new JLabel("Bir işlem seçiniz", SwingConstants.CENTER);

        JPanel centerPanel = new JPanel();
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.X_AXIS));
        centerPanel.add(Box.createHorizontalGlue());
        centerPanel.add(statusLabel);
        centerPanel.add(Box.createHorizontalGlue());

         bottomPanel.add(centerPanel, BorderLayout.CENTER);

       // Son olarak frame'e ekle
        frame.add(bottomPanel, BorderLayout.SOUTH);

        frame.add(case1Button);
        frame.add(case2Button);
        frame.add(case3Button);
        frame.add(case4Button);  
        frame.add(exitButton);
        frame.add(continueButton);
        frame.add(statusLabel);
        

             Map<String, String> countryMap = CountryData.getCountryMap();


            // CASE 1

            case1Button.addActionListener((ActionEvent e) -> {
    try {
        // Ülke seçimi
        String[] countryNames = countryMap.values().toArray(new String[0]);
        JComboBox<String> countryComboBox = new JComboBox<>(countryNames);
        int countryResult = JOptionPane.showConfirmDialog(frame, countryComboBox, "Ülke Seçiniz", JOptionPane.OK_CANCEL_OPTION);
        if (countryResult != JOptionPane.OK_OPTION) return;

        String selectedCountryName = (String) countryComboBox.getSelectedItem();
        String countryCode = countryMap.entrySet().stream()
                .filter(entry -> entry.getValue().equals(selectedCountryName))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(null);
        if (countryCode == null) return;

        // Tarih seçimi
        JPanel datePickerPanel = createDatePickerPanel();
        int dateResult = JOptionPane.showConfirmDialog(frame, datePickerPanel, "Tarih Seçiniz ", JOptionPane.OK_CANCEL_OPTION);
        if (dateResult != JOptionPane.OK_OPTION) return;

        JDatePickerImpl datePicker = (JDatePickerImpl) datePickerPanel;
        Date selectedDateObj = (Date) datePicker.getModel().getValue();

        String selectedDate;
        if (selectedDateObj == null) {
            selectedDate = "";  // boş ise güncel anlamına gelsin
        } else {
            selectedDate = new SimpleDateFormat("M/d/yy").format(selectedDateObj);
        }

        // E-posta adresi girişi (virgülle ayırmak yerine tek tek sorma)
        List<String> recipientEmails = new ArrayList<>();
        while (true) {
            String promptMessage = recipientEmails.isEmpty()
                    ? "Gerekli durumda uyarı gönderilecek mail adresinizi giriniz:"
                    : "başka bir mail adresine daha göndermek ister misiniz?";
            String emailInput = JOptionPane.showInputDialog(frame, promptMessage, "E-posta Adresi", JOptionPane.QUESTION_MESSAGE);

            if (emailInput == null || emailInput.trim().isEmpty()) {
                // Kullanıcı iptal etti veya boş bıraktı, döngüyü kır
                break;
            }
            recipientEmails.add(emailInput.trim());
        }

        // Basit bekleme mesajı için modal dialog
        JDialog waitingDialog = new JDialog(frame, "Lütfen Bekleyin...", true);
        JLabel waitingLabel = new JLabel("Veriler işleniyor, lütfen bekleyin...", JLabel.CENTER);
        waitingLabel.setBorder(BorderFactory.createEmptyBorder(20, 50, 20, 50));
        waitingDialog.add(waitingLabel);
        waitingDialog.pack();
        waitingDialog.setLocationRelativeTo(frame);

        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            CovidData data;
            String pdfPath;
            boolean mailSent = false;

            @Override
            protected Void doInBackground() throws Exception {
                // Veri çekme
                data = selectedDate.isEmpty()
                        ? CovidDataFetcher.fetchData(countryCode)
                        : CovidDataFetcher.fetchHistoricalData(countryCode, selectedDate);

                // PDF raporu oluşturma
                pdfPath = ReportService.generateReport(countryCode, selectedDate, data);

                // E-posta gönderimi
                if (data.cases > 50000 && !recipientEmails.isEmpty()) {
                    EmailService.sendWarningEmail(recipientEmails, countryCode, selectedDate.isEmpty() ? "Güncel" : selectedDate, (int) data.cases);
                    mailSent = true;
                }

                return null;
            }

            @Override
            @SuppressWarnings("UseSpecificCatch")
            protected void done() {
                waitingDialog.dispose();

                try {
                    get(); // olası hataları fırlat

                    JTextArea textArea = new JTextArea(
                        """
                        Rapor haz\u0131rland\u0131.
                        
                        \u00dclke: """ + selectedCountryName + "\n" +
                        "Tarih: " + (selectedDate.isEmpty() ? "Güncel" : selectedDate) + "\n" +
                        "Vaka: " + data.cases + "\n" +
                        "Ölüm: " + data.deaths + "\n" +
                        "İyileşen: " + data.recovered + "\n\n" +
                        "PDF raporu kaydedildi:\n" + pdfPath);
                    textArea.setEditable(false);
                    JScrollPane scrollPane = new JScrollPane(textArea);
                    scrollPane.setPreferredSize(new Dimension(450, 300));

                    JButton openPdfButton = new JButton("PDF'yi Aç");
                    JButton closeButton = new JButton("Kapat");

                    JDialog dialog = new JDialog(frame, "COVID-19 Raporu", true);
                    dialog.setLayout(new BorderLayout());
                    dialog.add(scrollPane, BorderLayout.CENTER);

                    JPanel buttonPanel = new JPanel();
                    buttonPanel.add(openPdfButton);
                    buttonPanel.add(closeButton);
                    dialog.add(buttonPanel, BorderLayout.SOUTH);

                    openPdfButton.addActionListener(ev -> {
                        try {
                            java.awt.Desktop.getDesktop().open(new java.io.File(pdfPath));
                        } catch (IOException ex) {
                            JOptionPane.showMessageDialog(dialog, "PDF açılamadı: " + ex.getMessage());
                        }
                    });

                    closeButton.addActionListener(ev -> dialog.dispose());

                    dialog.pack();
                    dialog.setLocationRelativeTo(frame);
                    dialog.setVisible(true);

                    if (mailSent) {
                        JOptionPane.showMessageDialog(frame, "✅ Rapor oluşturuldu.\n📧 Uyarı e-postası gönderildi.");
                    } else {
                        JOptionPane.showMessageDialog(frame, "✅ Rapor oluşturuldu.");
                    }

                    statusLabel.setText("✅ İşlem tamamlandı.");

                } catch (Exception ex) {
                    LoggerService.log("HATA: " + ex.getMessage());
                    ex.printStackTrace();
                    statusLabel.setText("❌ Hata oluştu.");
                    JOptionPane.showMessageDialog(frame, "❌ Hata: " + ex.getMessage());
                }
            }
        };

        worker.execute();
        waitingDialog.setVisible(true);

    } catch (HeadlessException ex) {
        LoggerService.log("HATA: " + ex.getMessage());
        ex.printStackTrace();
        statusLabel.setText("❌ Hata oluştu.");
        JOptionPane.showMessageDialog(frame, "❌ Hata: " + ex.getMessage());
    }
});



             
            // case 2
        
                 // case2Button orijinal özellikleri kaydet
Dimension originalSize2 = case2Button.getPreferredSize();
Color originalBgColor2 = case2Button.getBackground();
Color originalFgColor2 = case2Button.getForeground();
java.awt.Font originalFont2 = case2Button.getFont();

case2Button.setOpaque(true);
case2Button.setBorderPainted(false);

case2Button.addMouseListener(new MouseAdapter() {
    private javax.swing.Timer timer;

    @Override
    public void mouseEntered(MouseEvent e) {
        case2Button.setPreferredSize(new Dimension((int)(originalSize2.width * 1.3), (int)(originalSize2.height * 1.3)));
        case2Button.setFont(originalFont2.deriveFont(originalFont2.getSize() + 2f));
        case2Button.setBackground(new Color(70, 130, 180)); // Açık mavi (dilersen koyu yap)
        case2Button.setForeground(Color.WHITE);
        case2Button.revalidate();

        if (timer != null && timer.isRunning()) {
            timer.stop();
        }
        timer = new javax.swing.Timer(1500, ev -> {
            case2Button.setPreferredSize(originalSize2);
            case2Button.setFont(originalFont2);
            case2Button.setBackground(originalBgColor2);
            case2Button.setForeground(originalFgColor2);
            case2Button.revalidate();
            timer.stop();
        });
        timer.setRepeats(false);
        timer.start();
    }

    @Override
    public void mouseExited(MouseEvent e) {
        if (timer != null && timer.isRunning()) {
            timer.stop();
        }
        case2Button.setPreferredSize(originalSize2);
        case2Button.setFont(originalFont2);
        case2Button.setBackground(originalBgColor2);
        case2Button.setForeground(originalFgColor2);
        case2Button.revalidate();
    }
});


case2Button.addActionListener((ActionEvent e) -> {
    String[] countryNames = countryMap.values().toArray(new String[0]);
    JList<String> countryList = new JList<>(countryNames);
    countryList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); // Sadece tek seçim
    JScrollPane scrollPane = new JScrollPane(countryList);
    scrollPane.setPreferredSize(new Dimension(250, 150));

    int option = JOptionPane.showConfirmDialog(frame, scrollPane, "Ülke seçiniz", JOptionPane.OK_CANCEL_OPTION);
    if (option != JOptionPane.OK_OPTION) return;

    String selectedCountryName = countryList.getSelectedValue();
    if (selectedCountryName == null) {
        JOptionPane.showMessageDialog(frame, "Lütfen bir ülke seçiniz.");
        return;
    }

    String selectedCountryCode = countryMap.entrySet().stream()
        .filter(entry -> entry.getValue().equals(selectedCountryName))
        .map(Map.Entry::getKey)
        .findFirst()
        .orElse(null);

    if (selectedCountryCode == null) {
        JOptionPane.showMessageDialog(frame, "Ülke kodu bulunamadı.");
        return;
    }

    JPanel datePickerPanel = createDatePickerPanel();
    int dateResult = JOptionPane.showConfirmDialog(frame, datePickerPanel, "Tarih Seçiniz (Boş bırak güncel için)", JOptionPane.OK_CANCEL_OPTION);
    if (dateResult != JOptionPane.OK_OPTION) return;

    JDatePickerImpl datePicker = (JDatePickerImpl) datePickerPanel;
    Date selectedDateObj = (Date) datePicker.getModel().getValue();

    String selectedDate;
    if (selectedDateObj == null) {
        // Güncel tarih için bugünkü tarih formatında string gönderebiliriz.
        selectedDate = LocalDate.now().format(DateTimeFormatter.ofPattern("M/d/yy", Locale.US));
    } else {
        selectedDate = new SimpleDateFormat("M/d/yy").format(selectedDateObj);
    }

    // LoadingDialog oluştur (mesajı "Grafik hazırlanıyor..." şeklinde)
    LoadingDialog loadingDialog = new LoadingDialog(frame, "Lütfen bekleyin...\nGrafik hazırlanıyor...");

    // SwingWorker ile arka planda işlemi yap
    SwingWorker<Void, Void> worker = new SwingWorker<>() {
        @Override
        protected Void doInBackground() throws Exception {
            // Grafik oluşturma işlemi (uzun sürebilir)
            CovidApiChartMultipleCountries.createDailyChart(selectedCountryCode, selectedDate);
            return null;
        }

        @Override
        protected void done() {
            loadingDialog.dispose();
            statusLabel.setText("✅ Grafik oluşturuldu: " + selectedCountryName + " - " + selectedDate);
        }
    };

    worker.execute();
    loadingDialog.setVisible(true);
});

    


                         // case 3

                        // Orijinal stilleri sakla
Dimension originalSize3 = case3Button.getPreferredSize();
java.awt.Font originalFont3 = case3Button.getFont();
Color originalBgColor3 = case3Button.getBackground();
Color originalFgColor3 = case3Button.getForeground();

// ActionListener ve MouseListener birleşik
case3Button.addActionListener((ActionEvent e) -> {
    JPanel panel = new JPanel(new BorderLayout(10, 10));
    panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

    JPanel comboPanel = new JPanel();
    comboPanel.setLayout(new BoxLayout(comboPanel, BoxLayout.Y_AXIS));

    List<JComboBox<String>> comboBoxes = new ArrayList<>();

    JButton addButton = new JButton("➕ Ülke Ekle");
    JButton confirmButton = new JButton("✅ Ülkeleri Seç");

    String[] countryNames = countryMap.values().toArray(new String[0]);

    JComboBox<String> firstComboBox = new JComboBox<>(countryNames);
    firstComboBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, firstComboBox.getPreferredSize().height));
    comboBoxes.add(firstComboBox);
    comboPanel.add(firstComboBox);
    comboPanel.add(Box.createRigidArea(new Dimension(0, 8)));

    addButton.addActionListener(ev -> {
        JComboBox<String> comboBox = new JComboBox<>(countryNames);
        comboBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, comboBox.getPreferredSize().height));
        comboBoxes.add(comboBox);
        comboPanel.add(comboBox);
        comboPanel.add(Box.createRigidArea(new Dimension(0, 8)));
        comboPanel.revalidate();
        comboPanel.repaint();
    });

    confirmButton.addActionListener(ev -> {
        Set<String> selectedCountryNames = new LinkedHashSet<>();

        for (JComboBox<String> comboBox : comboBoxes) {
            String selectedName = (String) comboBox.getSelectedItem();
            if (selectedName != null) {
                selectedCountryNames.add(selectedName);
            }
        }

        if (selectedCountryNames.isEmpty()) {
            JOptionPane.showMessageDialog(panel, "Lütfen en az 1 ülke seçiniz.");
            return;
        }

        String[] graphTypes = { "İyileşen Sayısı", "Toplam Vaka", "Toplam Ölüm" };

        String selectedGraphType = (String) JOptionPane.showInputDialog(
                panel,
                "Grafik türünü seçin:",
                "Grafik Tipi Seçimi",
                JOptionPane.QUESTION_MESSAGE,
                null,
                graphTypes,
                graphTypes[0]);

        if (selectedGraphType == null) {
            return; // iptal
        }

        // Loading dialog oluştur
        LoadingDialog loadingDialog = new LoadingDialog(frame, "Lütfen bekleyin...\nGrafik hazırlanıyor...");

        // Grafik oluşturma işlemi için SwingWorker
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                CompireGrafik.compareCountriesWithType(selectedCountryNames.toArray(new String[0]), selectedGraphType);
                return null;
            }

            @Override
            protected void done() {
                loadingDialog.dispose();
                statusLabel.setText("✅ " + selectedGraphType + " grafiği oluşturuldu.");
                SwingUtilities.getWindowAncestor(panel).dispose(); // dialog kapat
            }
        };

        worker.execute();
        loadingDialog.setVisible(true);
    });

    JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
    buttonPanel.add(addButton);
    buttonPanel.add(confirmButton);

    panel.add(new JLabel("Karşılaştırmak istediğiniz ülkeleri seçin:"), BorderLayout.NORTH);
    JScrollPane scrollPane = new JScrollPane(comboPanel);
    scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
    panel.add(scrollPane, BorderLayout.CENTER);
    panel.add(buttonPanel, BorderLayout.SOUTH);

    JDialog dialog = new JDialog(frame, "Ülke Karşılaştırma", true);
    dialog.setContentPane(panel);
    dialog.setSize(450, 350);
    dialog.setLocationRelativeTo(frame);
    dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
    dialog.setVisible(true);
});

case3Button.addMouseListener(new MouseAdapter() {
    private javax.swing.Timer timer;

    @Override
    public void mouseEntered(MouseEvent e) {
        case3Button.setPreferredSize(new Dimension((int)(originalSize3.width * 1.3), (int)(originalSize3.height * 1.3)));
        case3Button.setFont(originalFont3.deriveFont(originalFont3.getSize() + 2f));
        case3Button.setBackground(new Color(70, 130, 180)); // Koyu mavi (Steel Blue)
        case3Button.setForeground(Color.WHITE);
        case3Button.revalidate();

        if (timer != null && timer.isRunning()) {
            timer.stop();
        }
        timer = new javax.swing.Timer(1500, ev -> {
            case3Button.setPreferredSize(originalSize3);
            case3Button.setFont(originalFont3);
            case3Button.setBackground(originalBgColor3);
            case3Button.setForeground(originalFgColor3);
            case3Button.revalidate();
            timer.stop();
        });
        timer.setRepeats(false);
        timer.start();
    }

    @Override
    public void mouseExited(MouseEvent e) {
        if (timer != null && timer.isRunning()) {
            timer.stop();
        }
        case3Button.setPreferredSize(originalSize3);
        case3Button.setFont(originalFont3);
        case3Button.setBackground(originalBgColor3);
        case3Button.setForeground(originalFgColor3);
        case3Button.revalidate();
    }
});






                // case4

Dimension originalSize4 = case4Button.getPreferredSize();
java.awt.Font originalFont4 = case4Button.getFont();
Color originalBgColor4 = case4Button.getBackground();
Color originalFgColor4 = case4Button.getForeground();

case4Button.addActionListener(e -> {
    JPanel panel = new JPanel(new BorderLayout(10, 10));
    panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

    JTextArea logArea = new JTextArea();
    logArea.setEditable(false);
    JScrollPane scrollPane = new JScrollPane(logArea);
    scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);

    
    try (BufferedReader reader = new BufferedReader(new FileReader("log.txt"))) {
        String line;
        StringBuilder content = new StringBuilder();
        while ((line = reader.readLine()) != null) {
            content.append(line).append("\n");
        }
        logArea.setText(content.toString());
    } catch (IOException ex) {
        logArea.setText("Log dosyası okunamadı veya bulunamadı.");
    }

    panel.add(new JLabel("Log Kayıtları:"), BorderLayout.NORTH);
    panel.add(scrollPane, BorderLayout.CENTER);

    JDialog dialog = new JDialog(frame, "Log Kayıtları", true);
    dialog.setContentPane(panel);
    dialog.setSize(600, 400);
    dialog.setLocationRelativeTo(frame);
    dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
    dialog.setVisible(true);
});


case4Button.addMouseListener(new MouseAdapter() {
    @Override
    public void mouseEntered(MouseEvent e) {
        case4Button.setPreferredSize(new Dimension((int)(originalSize4.width * 1.3), (int)(originalSize4.height * 1.3)));
        case4Button.setFont(originalFont4.deriveFont(originalFont4.getSize() + 2f));
        case4Button.setBackground(new Color(70, 130, 180)); // Koyu mavi
        case4Button.setForeground(Color.WHITE);
        case4Button.revalidate();
    }
    @Override
    public void mouseExited(MouseEvent e) {
        case4Button.setPreferredSize(originalSize4);
        case4Button.setFont(originalFont4);
        case4Button.setBackground(originalBgColor4);
        case4Button.setForeground(originalFgColor4);
        case4Button.revalidate();
    }
});



            // ÇIKIŞ
           
         // Orijinal renkleri sakla
Color exitOriginalColor = exitButton.getBackground();
Color continueOriginalColor = continueButton.getBackground();

continueButton.addActionListener(e -> {
    JOptionPane.showMessageDialog(frame, "İşleminize devam edebilirsiniz");
});

// Exit buton ayarları
exitButton.setOpaque(true);
exitButton.setBorderPainted(false);

exitButton.addActionListener(e -> {
    frame.dispose();
    System.exit(0);
});

exitButton.addMouseListener(new MouseAdapter() {
    @Override
    public void mouseEntered(MouseEvent e) {
        exitButton.setFont(exitButton.getFont().deriveFont(16f));
        exitButton.setBackground(new Color(217, 48, 37)); // Google kırmızısı (#D93025)
        exitButton.setForeground(Color.WHITE);
    }
    @Override
    public void mouseExited(MouseEvent e) {
        exitButton.setFont(exitButton.getFont().deriveFont(14f));
        exitButton.setBackground(exitOriginalColor); // Orijinal rengi geri al
        exitButton.setForeground(Color.BLACK);
    }
});

// Continue buton hover efekti
continueButton.setOpaque(true);
continueButton.setBorderPainted(false);

continueButton.addMouseListener(new MouseAdapter() {
    @Override
    public void mouseEntered(MouseEvent e) {
        continueButton.setFont(continueButton.getFont().deriveFont(16f));
        continueButton.setBackground(new Color(60, 179, 113)); // Yeşil ton (Medium Sea Green)
        continueButton.setForeground(Color.WHITE);
    }
    @Override
    public void mouseExited(MouseEvent e) {
        continueButton.setFont(continueButton.getFont().deriveFont(14f));
        continueButton.setBackground(continueOriginalColor);
        continueButton.setForeground(Color.BLACK);
    }
});

         // Alt panel BorderLayout yapıyoruz
          

        // İki alt panel oluşturuyoruz: solda ve sağda hizalamak için
         JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
          JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));

         leftPanel.add(continueButton);  // sadece solda
          rightPanel.add(exitButton);     // sadece sağda

         bottomPanel.add(leftPanel, BorderLayout.WEST);
         bottomPanel.add(rightPanel, BorderLayout.EAST);
 
         frame.add(bottomPanel, BorderLayout.SOUTH);
         frame.setSize(600, 450 );
         frame.setVisible(true);

    });
}

    private static JPanel createDatePickerPanel() {
        UtilDateModel model = new UtilDateModel();
        Properties p = new Properties();
        p.put("text.today", "Bugün");
        p.put("text.month", "Ay");
        p.put("text.year", "Yıl");
        JDatePanelImpl datePanel = new JDatePanelImpl(model, p);
        return new JDatePickerImpl(datePanel, new DateComponentFormatter());
    }
}



