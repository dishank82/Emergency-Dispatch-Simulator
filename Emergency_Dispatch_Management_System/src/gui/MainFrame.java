package gui;

import dispatch.DispatchManager;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.event.KeyEvent;

/**
 * VIEW: the single main window. It only assembles the panels with layout managers
 * (no absolute positioning anywhere):
 *
 *   BorderLayout frame
 *     WEST   JTabbedPane            area 1: Add Response Unit / Report Incident forms
 *     CENTER OutputPanel            area 3: scrollable JTextArea for results, reports, errors
 *     EAST   BorderLayout panel     area 2: OperationsPanel (view + dispatch) over StatusChartPanel
 *     menu bar: File -> Load, Save, Exit
 */
public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final UnitFormPanel unitForm = new UnitFormPanel();
    private final IncidentFormPanel incidentForm = new IncidentFormPanel();
    private final OperationsPanel operations = new OperationsPanel();
    private final OutputPanel output = new OutputPanel();
    private final StatusChartPanel chart;

    private final JMenuItem loadItem = new JMenuItem("Load", KeyEvent.VK_L);
    private final JMenuItem saveItem = new JMenuItem("Save", KeyEvent.VK_S);
    private final JMenuItem exitItem = new JMenuItem("Exit", KeyEvent.VK_X);

    public MainFrame(DispatchManager model) {
        super("Emergency Response Control Centre");
        this.chart = new StatusChartPanel(model);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(6, 6));
        setJMenuBar(buildMenuBar());

        JTabbedPane forms = new JTabbedPane();
        forms.addTab("Add Response Unit", unitForm);
        forms.addTab("Report Incident", incidentForm);
        forms.setBorder(BorderFactory.createTitledBorder("Create"));

        JPanel east = new JPanel(new BorderLayout(0, 6));
        east.setBorder(BorderFactory.createTitledBorder("Inspect and dispatch"));
        east.add(operations, BorderLayout.NORTH);
        east.add(chart, BorderLayout.CENTER);

        add(forms, BorderLayout.WEST);
        add(output, BorderLayout.CENTER);
        add(east, BorderLayout.EAST);

        pack();
        // The frame may not be shrunk below the packed size. At that size every area is
        // exactly as wide as it needs to be, so a smaller window would start clipping the
        // forms and would leave the results panel too narrow to read. The packed window is
        // about 1000 x 690, which fits a 1024 x 768 screen and a 1366 x 768 screen.
        setMinimumSize(getPreferredSize());
        setLocationRelativeTo(null);
    }

    private JMenuBar buildMenuBar() {
        JMenu file = new JMenu("File");
        file.setMnemonic(KeyEvent.VK_F);
        file.add(loadItem);
        file.add(saveItem);
        file.addSeparator();
        file.add(exitItem);

        JMenuBar bar = new JMenuBar();
        bar.add(file);
        return bar;
    }

    public UnitFormPanel getUnitForm() { return unitForm; }
    public IncidentFormPanel getIncidentForm() { return incidentForm; }
    public OperationsPanel getOperations() { return operations; }
    public OutputPanel getOutput() { return output; }
    public StatusChartPanel getChart() { return chart; }
    public JMenuItem getLoadItem() { return loadItem; }
    public JMenuItem getSaveItem() { return saveItem; }
    public JMenuItem getExitItem() { return exitItem; }
}
