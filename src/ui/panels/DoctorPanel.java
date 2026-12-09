package ui.panels;

import model.Doctor;
import ui.ServiceContext;
import ui.theme.UITheme;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Doctor Management screen with JTable listing, ID/keyword search,
 * and Add/Edit/Delete form backed by DoctorService and MySQL.
 */
public class DoctorPanel extends JPanel implements RefreshablePanel {

    private final ServiceContext context;
    private final Runnable onQueueChanged;

    private final JTextField searchField;
    private final DefaultTableModel tableModel;
    private final JTable doctorTable;

    private final JLabel formTitleLabel;
    private final JTextField nameField;
    private final JTextField emailField;
    private final JTextField phoneField;
    private final JTextField specializationField;
    private final JTextField licenseField;
    private final JTextField departmentField;
    private final JButton saveButton;
    private final JButton deleteButton;

    private Integer editingDoctorId = null;

    public DoctorPanel(ServiceContext context, Runnable onQueueChanged) {
        this.context = context;
        this.onQueueChanged = onQueueChanged;

        setLayout(new BorderLayout(16, 0));
        setBackground(UITheme.CANVAS_BG);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        // Left/Center Table Card
        JPanel tableCard = UITheme.createCardPanel();
        tableCard.setLayout(new BorderLayout(0, 12));

        JPanel searchBar = new JPanel(new BorderLayout(10, 0));
        searchBar.setOpaque(false);
        searchField = UITheme.createTextField();
        searchField.setToolTipText("Search by Doctor ID, Name, Specialization or License");

        JPanel searchButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchButtons.setOpaque(false);
        JButton searchBtn = UITheme.createPrimaryButton("Search");
        JButton resetBtn = UITheme.createSecondaryButton("Show All");
        searchButtons.add(searchBtn);
        searchButtons.add(resetBtn);

        searchBar.add(UITheme.createFieldLabel("Find Doctor:"), BorderLayout.WEST);
        searchBar.add(searchField, BorderLayout.CENTER);
        searchBar.add(searchButtons, BorderLayout.EAST);

        tableModel = new DefaultTableModel(
                new String[]{"ID", "Name", "Specialization", "License No.", "Department", "Email", "Phone"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        doctorTable = new JTable(tableModel);
        UITheme.styleTable(doctorTable);
        doctorTable.getColumnModel().getColumn(0).setPreferredWidth(45);
        doctorTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                populateFormFromSelection();
            }
        });

        tableCard.add(searchBar, BorderLayout.NORTH);
        tableCard.add(UITheme.wrapTable(doctorTable), BorderLayout.CENTER);

        // Right Form Card
        JPanel formCard = UITheme.createCardPanel();
        formCard.setPreferredSize(new Dimension(355, 0));
        formCard.setLayout(new BorderLayout(0, 10));

        formTitleLabel = UITheme.createSectionHeader("Add New Doctor");
        formCard.add(formTitleLabel, BorderLayout.NORTH);

        JPanel fieldsPanel = new JPanel();
        fieldsPanel.setBackground(Color.WHITE);
        fieldsPanel.setLayout(new BoxLayout(fieldsPanel, BoxLayout.Y_AXIS));

        nameField = UITheme.createTextField();
        emailField = UITheme.createTextField();
        phoneField = UITheme.createTextField();
        specializationField = UITheme.createTextField();
        licenseField = UITheme.createTextField();
        departmentField = UITheme.createTextField();

        addLabeledField(fieldsPanel, "Full Name *", nameField);
        addLabeledField(fieldsPanel, "Email Address *", emailField);
        addLabeledField(fieldsPanel, "Phone Number *", phoneField);
        addLabeledField(fieldsPanel, "Specialization *", specializationField);
        addLabeledField(fieldsPanel, "License Number *", licenseField);
        addLabeledField(fieldsPanel, "Department *", departmentField);

        JScrollPane fieldsScroll = new JScrollPane(fieldsPanel);
        fieldsScroll.setBorder(null);
        fieldsScroll.getViewport().setBackground(Color.WHITE);
        fieldsScroll.getVerticalScrollBar().setUnitIncrement(12);

        JPanel btnPanel = new JPanel(new GridLayout(3, 1, 0, 8));
        btnPanel.setOpaque(false);
        saveButton = UITheme.createPrimaryButton("Add Doctor");
        JButton clearButton = UITheme.createSecondaryButton("New / Clear Form");
        deleteButton = UITheme.createDangerButton("Delete Selected Doctor");
        deleteButton.setEnabled(false);

        btnPanel.add(saveButton);
        btnPanel.add(clearButton);
        btnPanel.add(deleteButton);

        formCard.add(fieldsScroll, BorderLayout.CENTER);
        formCard.add(btnPanel, BorderLayout.SOUTH);

        add(tableCard, BorderLayout.CENTER);
        add(formCard, BorderLayout.EAST);

        // Listeners
        searchBtn.addActionListener(e -> performSearch());
        resetBtn.addActionListener(e -> {
            searchField.setText("");
            refreshData();
        });
        saveButton.addActionListener(e -> saveOrUpdateDoctor());
        clearButton.addActionListener(e -> resetForm());
        deleteButton.addActionListener(e -> deleteSelectedDoctor());
    }

    private void addLabeledField(JPanel panel, String label, JTextField field) {
        JLabel lbl = UITheme.createFieldLabel(label);
        lbl.setAlignmentX(LEFT_ALIGNMENT);
        field.setMinimumSize(new Dimension(180, 32));
        field.setPreferredSize(new Dimension(200, 32));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        field.setAlignmentX(LEFT_ALIGNMENT);
        panel.add(lbl);
        panel.add(Box.createVerticalStrut(3));
        panel.add(field);
        panel.add(Box.createVerticalStrut(7));
    }

    @Override
    public void refreshData() {
        SwingWorker<List<Doctor>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Doctor> doInBackground() throws Exception {
                return context.getDoctorService().getAllDoctors();
            }

            @Override
            protected void done() {
                try {
                    populateTable(get());
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UITheme.showError(DoctorPanel.this, "Failed to load doctors: " + cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void performSearch() {
        String query = searchField.getText().trim();
        if (query.isEmpty()) {
            refreshData();
            return;
        }
        SwingWorker<List<Doctor>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Doctor> doInBackground() throws Exception {
                if (query.matches("\\d+")) {
                    List<Doctor> single = new ArrayList<>();
                    single.add(context.getDoctorService().getDoctorById(Integer.parseInt(query)));
                    return single;
                }
                String lower = query.toLowerCase();
                List<Doctor> all = context.getDoctorService().getAllDoctors();
                List<Doctor> filtered = new ArrayList<>();
                for (Doctor d : all) {
                    if (d.getName().toLowerCase().contains(lower)
                            || d.getSpecialization().toLowerCase().contains(lower)
                            || d.getLicenseNumber().toLowerCase().contains(lower)
                            || d.getDepartment().toLowerCase().contains(lower)) {
                        filtered.add(d);
                    }
                }
                return filtered;
            }

            @Override
            protected void done() {
                try {
                    List<Doctor> results = get();
                    populateTable(results);
                    if (results.isEmpty()) {
                        UITheme.showWarning(DoctorPanel.this, "No doctors matched '" + query + "'.");
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UITheme.showError(DoctorPanel.this, cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void saveOrUpdateDoctor() {
        String name = nameField.getText();
        String email = emailField.getText();
        String phone = phoneField.getText();
        String spec = specializationField.getText();
        String license = licenseField.getText();
        String dept = departmentField.getText();
        Integer targetId = editingDoctorId;

        saveButton.setEnabled(false);
        SwingWorker<String, Void> worker = new SwingWorker<>() {
            @Override
            protected String doInBackground() throws Exception {
                if (targetId == null) {
                    Doctor created = context.getDoctorService().addDoctor(name, email, phone, spec, license, dept);
                    return "Doctor '" + created.getName() + "' added (ID: " + created.getDoctorId() + ").";
                } else {
                    context.getDoctorService().updateDoctor(targetId, name, email, phone, spec, license, dept);
                    return "Doctor ID " + targetId + " updated successfully.";
                }
            }

            @Override
            protected void done() {
                saveButton.setEnabled(true);
                try {
                    String msg = get();
                    UITheme.showSuccess(DoctorPanel.this, msg);
                    resetForm();
                    refreshData();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UITheme.showError(DoctorPanel.this, cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void deleteSelectedDoctor() {
        if (editingDoctorId == null) {
            return;
        }
        int idToDelete = editingDoctorId;
        String name = nameField.getText().trim();
        if (!UITheme.confirmAction(this,
                "Delete Doctor '" + name + "' (ID: " + idToDelete + ")?\n"
                        + "Related audio files, requests, and reports will also be removed.",
                "Confirm Doctor Deletion")) {
            return;
        }

        deleteButton.setEnabled(false);
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                context.getDoctorService().deleteDoctor(idToDelete);
                context.getQueueService().syncQueueFromDatabase();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    UITheme.showSuccess(DoctorPanel.this, "Doctor ID " + idToDelete + " deleted successfully.");
                    resetForm();
                    refreshData();
                    onQueueChanged.run();
                } catch (Exception ex) {
                    deleteButton.setEnabled(true);
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UITheme.showError(DoctorPanel.this, cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void populateTable(List<Doctor> doctors) {
        tableModel.setRowCount(0);
        for (Doctor d : doctors) {
            tableModel.addRow(new Object[]{
                    d.getDoctorId(),
                    d.getName(),
                    d.getSpecialization(),
                    d.getLicenseNumber(),
                    d.getDepartment(),
                    d.getEmail(),
                    d.getPhone()
            });
        }
    }

    private void populateFormFromSelection() {
        int viewRow = doctorTable.getSelectedRow();
        if (viewRow < 0) {
            return;
        }
        int row = doctorTable.convertRowIndexToModel(viewRow);
        editingDoctorId = (Integer) tableModel.getValueAt(row, 0);
        nameField.setText(String.valueOf(tableModel.getValueAt(row, 1)));
        specializationField.setText(String.valueOf(tableModel.getValueAt(row, 2)));
        licenseField.setText(String.valueOf(tableModel.getValueAt(row, 3)));
        departmentField.setText(String.valueOf(tableModel.getValueAt(row, 4)));
        emailField.setText(String.valueOf(tableModel.getValueAt(row, 5)));
        phoneField.setText(String.valueOf(tableModel.getValueAt(row, 6)));

        formTitleLabel.setText("Edit Doctor #" + editingDoctorId);
        saveButton.setText("Update Doctor");
        deleteButton.setEnabled(true);
    }

    public JTable getDoctorTable() {
        return doctorTable;
    }

    public JTextField getDepartmentField() {
        return departmentField;
    }

    public void resetFormForTest() {
        resetForm();
    }

    private void resetForm() {
        editingDoctorId = null;
        doctorTable.clearSelection();
        nameField.setText("");
        emailField.setText("");
        phoneField.setText("");
        specializationField.setText("");
        licenseField.setText("");
        departmentField.setText("");
        formTitleLabel.setText("Add New Doctor");
        saveButton.setText("Add Doctor");
        deleteButton.setEnabled(false);
    }
}
