import java.awt.*;
import java.io.*;
import java.util.*;
import javax.swing.*;


public class EVMApp extends JFrame {
    
    private static final String VOTES_FILE = "votes.dat";
    private static final String VOTED_FILE = "voters.dat";

    private static final String ADMIN_PASSWORD = "admin123";

    private Map<String, Integer> votes;   // candidate -> votes
    private Set<String> votedVoterIds;    // voter IDs who already voted
    private java.util.List<String> candidates;

    private JComboBox<String> candidateCombo;
    private JTextField voterIdField;
    private JButton voteButton;
    private JLabel statusLabel;

    public EVMApp() {
        super("Electronic Voting Machine - Demo");

        candidates = Arrays.asList("Alice", "Bob", "Charlie", "Diana");

        loadState();

        buildGui();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(520, 300);
        setLocationRelativeTo(null);
        setVisible(true);
    }

    //  GUI layout
    private void buildGui() {
        setLayout(new BorderLayout(10, 10));

        JLabel header = new JLabel("Electronic Voting Machine (Demo)", SwingConstants.CENTER);
        header.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        add(header, BorderLayout.NORTH);

        JPanel center = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        center.add(new JLabel("Voter ID:"), gbc);

        voterIdField = new JTextField();
        gbc.gridx = 1; gbc.gridy = 0; gbc.weightx = 1.0;
        center.add(voterIdField, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        center.add(new JLabel("Select Candidate:"), gbc);

        candidateCombo = new JComboBox<>(candidates.toArray(new String[0]));
        gbc.gridx = 1; gbc.gridy = 1;
        center.add(candidateCombo, gbc);

        voteButton = new JButton("Cast Vote");
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2;
        center.add(voteButton, gbc);

        add(center, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        statusLabel = new JLabel("Ready");
        bottom.add(statusLabel, BorderLayout.WEST);

        JPanel rightButtons = new JPanel();
        JButton adminBtn = new JButton("Admin Panel");
        rightButtons.add(adminBtn);
        bottom.add(rightButtons, BorderLayout.EAST);

        add(bottom, BorderLayout.SOUTH);

        voteButton.addActionListener(e -> castVote());
        adminBtn.addActionListener(e -> showAdminLogin());
    }

    private void castVote() {
        String voterId = voterIdField.getText().trim();
        if (voterId.isEmpty()) {
            showStatus("Enter Voter ID", true);
            return;
        }

        if (!voterId.matches("[A-Za-z0-9\\-]{3,30}")) {
            showStatus("Invalid Voter ID format", true);
            return;
        }

        synchronized (this) {
            if (votedVoterIds.contains(voterId)) {
                showStatus("This Voter ID has already voted.", true);
                return;
            }

            String candidate = (String) candidateCombo.getSelectedItem();
            votes.put(candidate, votes.getOrDefault(candidate, 0) + 1);
            votedVoterIds.add(voterId);
            saveState();

            showStatus("Vote cast successfully for " + candidate + " — Thank you!", false);
            voterIdField.setText("");
        }
    }

    private void showStatus(String msg, boolean isError) {
        statusLabel.setText(msg);
        if (isError) statusLabel.setForeground(Color.RED);
        else statusLabel.setForeground(new Color(0, 100, 0));
    }

    private void showAdminLogin() {
        JPasswordField pwd = new JPasswordField();
        int action = JOptionPane.showConfirmDialog(this, pwd, "Enter Admin Password",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (action == JOptionPane.OK_OPTION) {
            String entered = new String(pwd.getPassword());
            if (ADMIN_PASSWORD.equals(entered)) {
                showAdminPanel();
            } else {
                JOptionPane.showMessageDialog(this, "Incorrect password.", "Access Denied", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showAdminPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        JTextArea resultArea = new JTextArea(10, 30);
        resultArea.setEditable(false);

        StringBuilder sb = new StringBuilder();
        sb.append("Election Results:\n\n");
        int total = 0;
        for (String c : candidates) {
            int v = votes.getOrDefault(c, 0);
            sb.append(String.format("%-10s : %d\n", c, v));
            total += v;
        }
        sb.append("\nTotal Votes: " + total + "\n");
        resultArea.setText(sb.toString());

        panel.add(new JScrollPane(resultArea), BorderLayout.CENTER);

        JPanel bottom = new JPanel();
        JButton resetBtn = new JButton("Reset Election (clear votes)");
        JButton exportBtn = new JButton("Export Results (CSV)");
        bottom.add(exportBtn);
        bottom.add(resetBtn);
        panel.add(bottom, BorderLayout.SOUTH);

        JDialog dialog = new JDialog(this, "Admin Panel", true);
        dialog.getContentPane().add(panel);
        dialog.pack();
        dialog.setLocationRelativeTo(this);

        // Reset action with confirmation
        resetBtn.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(dialog,
                    "This will clear all votes and voter IDs. Are you sure?", "Confirm Reset", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                synchronized (this) {
                    votes.clear();
                    votedVoterIds.clear();
                    saveState();
                    resultArea.setText("Election has been reset.\n");
                    showStatus("Election reset by admin", false);
                }
            }
        });

        exportBtn.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Save results as CSV");
            int ret = chooser.showSaveDialog(dialog);
            if (ret == JFileChooser.APPROVE_OPTION) {
                File file = chooser.getSelectedFile();
                try (PrintWriter pw = new PrintWriter(file)) {
                    pw.println("Candidate, Votes");
                    for (String c : candidates) {
                        pw.println(c + "," + votes.getOrDefault(c, 0));
                    }
                    JOptionPane.showMessageDialog(dialog, "Exported to " + file.getAbsolutePath());
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(dialog, "Failed to export: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        dialog.setVisible(true);
    }

    @SuppressWarnings("unchecked")
    private void loadState() {
        votes = new LinkedHashMap<>();
        for (String c : candidates) votes.put(c, 0);
        votedVoterIds = new HashSet<>();

        File vf = new File(VOTES_FILE);
        if (vf.exists()) {
            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(vf))) {
                Object obj = ois.readObject();
                if (obj instanceof Map) {
                    Map<?, ?> loaded = (Map<?, ?>) obj;
                    for (String c : candidates) {
                        Object val = loaded.get(c);
                        if (val instanceof Integer) votes.put(c, (Integer) val);
                    }
                }
            } catch (Exception e) {
                System.err.println("Could not read votes file: " + e.getMessage());
            }
        }

        File vf2 = new File(VOTED_FILE);
        if (vf2.exists()) {
            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(vf2))) {
                Object obj = ois.readObject();
                if (obj instanceof Set) {
                    votedVoterIds = (Set<String>) obj;
                }
            } catch (Exception e) {
                System.err.println("Could not read voters file: " + e.getMessage());
            }
        }
    }

    private void saveState() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(VOTES_FILE))) {
            oos.writeObject(votes);
        } catch (Exception e) {
            System.err.println("Failed to save votes: " + e.getMessage());
        }

        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(VOTED_FILE))) {
            oos.writeObject(votedVoterIds);
        } catch (Exception e) {
            System.err.println("Failed to save voter IDs: " + e.getMessage());
        }
    }

    public static void main(String[] args) { 
        SwingUtilities.invokeLater(() -> new EVMApp());
    }
}
