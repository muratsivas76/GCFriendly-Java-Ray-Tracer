// Murat Inan
package net.murat.gui;

// JAVA
import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.io.OutputStream;
import java.io.FileOutputStream;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.imageio.ImageIO;

// CUSTOM
import net.murat.light.*;
import net.murat.material.*;
import net.murat.shape.*;
import net.murat.math.*;
import net.murat.lovert.*;
import net.murat.util.*;

public class MuratRayTracerGUI extends JFrame {
  private Camera camera = new Camera();
  private int bgColor = 0xFF0000FF;
  private int width = 800;
  private int height = 600;
  
  private final double MILD = 1000.0;
  
  private int CURSCN = -1;
  
  private MuratRayTracer currentTracer = new MuratRayTracer(new Scene(), width, height, bgColor);
  
  private final JFileChooser textChooser = new JFileChooser();
  private final JFileChooser imageChooser = new JFileChooser();
  private final JFileChooser objChooser = new JFileChooser();
  private final JFileChooser objTextChooser = new JFileChooser();
  
  private final Color[] selectedTextColor = {Color.BLACK};
  
  private final JButton fromFileBtn = ModernComponentFactory.createPrimaryButton("FromTXT");
  private final JButton fromObjBtn = ModernComponentFactory.createPrimaryButton("FromOBJ");
  private final JButton saveBtn = ModernComponentFactory.createPrimaryButton("Save");
  private final JButton renderBtn = ModernComponentFactory.createPrimaryButton("Render");
  private final JButton startBtn = ModernComponentFactory.createPrimaryButton("Start");
  private final JButton generateSceneImagesButton = ModernComponentFactory.createPrimaryButton("Generate From Dir");
  
  private final JButton fantasmaButton = new JButton("F");
  
  private String lastSelectedMaterialType = "";
  private String lastSelectedMaterialParams = "";
  
  private BufferedImage renderImage;
  private final RenderPanel renderPanel = new RenderPanel();
  
  private final JTextField countField = ModernComponentFactory.createTextField("6");
  
  private int FRAME_COUNT = 6;
  
  private boolean isCancelledAnimation = false;
  
  // Transform fields
  private final JTextField txField = ModernComponentFactory.createTextField("0.0");
  private final JTextField tyField = ModernComponentFactory.createTextField("0.5");
  private final JTextField tzField = ModernComponentFactory.createTextField("0.0");
  private final JTextField rxField = ModernComponentFactory.createTextField("0.0");
  private final JTextField ryField = ModernComponentFactory.createTextField("0.0");
  private final JTextField rzField = ModernComponentFactory.createTextField("0.0");
  private final JTextField sxField = ModernComponentFactory.createTextField("1.0");
  private final JTextField syField = ModernComponentFactory.createTextField("1.0");
  private final JTextField szField = ModernComponentFactory.createTextField("1.0");
  
  // Camera & render
  private final JTextField camPosField = ModernComponentFactory.createTextField("0,1,5");
  private final JTextField camLookField = ModernComponentFactory.createTextField("0,0,-5");
  private final JTextField camUpField = ModernComponentFactory.createTextField("0,1,0");
  private final JTextField fovField = ModernComponentFactory.createTextField("60");
  private final JTextField depthField = ModernComponentFactory.createTextField("2");
  private final JTextField ssGridField = ModernComponentFactory.createTextField("1");
  private final JTextField widthField = ModernComponentFactory.createTextField("800");
  private final JTextField heightField = ModernComponentFactory.createTextField("600");
  private final JTextField bgColorField = ModernComponentFactory.createTextField("0xFF0000FF");
  private final JTextField camSumSubField = ModernComponentFactory.createTextField("0,0,0:0,0,0");
  
  // Checkboxes
  private final JCheckBox reflcbox = ModernComponentFactory.createCheckbox("Reflective:");
  private final JCheckBox refrcbox = ModernComponentFactory.createCheckbox("Refractive:");
  private final JCheckBox shadowcbox = ModernComponentFactory.createCheckbox("Shadow:");
  private final JCheckBox selfshadowcbox = ModernComponentFactory.createCheckbox("SelfShadow:");
  private final JCheckBox usebgcbox = ModernComponentFactory.createCheckbox("UseBGColor:");
  
  // Combos
  private JComboBox<String> shapeCombo;
  private JComboBox<String> materialCombo;
  private JComboBox<String> lightCombo;
  
  private boolean processing = false;
  
  private final JTextPane mathTextPane = new JTextPane();
  
  // Text areas
  private final JTextArea shapeParamArea = ModernComponentFactory.createTextArea(15, 55);
  private final JTextArea materialParamArea = ModernComponentFactory.createTextArea(12, 55);
  private final JTextArea lightParamArea = ModernComponentFactory.createTextArea(12, 55);
  private final JTextArea shapesListArea = ModernComponentFactory.createTextArea(12,55);
  private final JTextArea lightsListArea = ModernComponentFactory.createTextArea(12,55);
  
  public MuratRayTracerGUI() {
    setTitle("Murat Ray Tracer GUI");
    setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    setSize(1250, 740);
    setLocationRelativeTo(null);
    
    textChooser.setFileFilter(new FilterText());
    imageChooser.setFileFilter(new FilterImage());
    objChooser.setFileFilter(new FilterObj());
    objTextChooser.setFileFilter(new FilterObjText());
    
    textChooser.setCurrentDirectory(new File("scenes"));
    imageChooser.setCurrentDirectory(new File("images"));
    objChooser.setCurrentDirectory(new File("mesh"));
    objTextChooser.setCurrentDirectory(new File("scenes"));
    
    JTabbedPane tabbedPane = ModernComponentFactory.createTabbedPane();
    
    JButton eBtn = ModernComponentFactory.createPrimaryButton("EXIT");
    eBtn.setMnemonic(KeyEvent.VK_Q);
    eBtn.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent evt) {
          System.exit(0);
        }
    });
    
    mathTextPane.setContentType("text/html");
    mathTextPane.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
    mathTextPane.setFont(new Font("Comic Sans MS", 0, 22));
    
    JPanel mathPanel = new JPanel(new BorderLayout());
    mathPanel.add("Center", new JScrollPane(mathTextPane));
    
    char[] arabicArray = ArabicTool.getArabicchr();
    char[] latinArray = ArabicTool.getLatinchr();
    
    char arabicVal = 'a';
    char latinKey = 'b';
    
    final char NCHR = '\n';
    final char RCHR = '\r';
    
    StringBuilder sbar = new StringBuilder();
    sbar.append("<html><body>");
    sbar.append("<font size= \"6\">Start Arabic/Farsi words with 'AR:::' please.<br/>");
    sbar.append("Example, word: AR:::slam<br/><br/></font>");
    
    for (int i = 0; i < ArabicTool.alen; i++) {
      arabicVal = arabicArray[i];
      latinKey = latinArray[i];
      
      if (latinKey == NCHR || latinKey == RCHR) {
        continue;
      }
      
      sbar.append("<font size=\"6\">Latin: [<font color=\"red\">");
      sbar.append(latinKey);
      sbar.append("</font>] = Arabic: [<font color=\"blue\">");
      sbar.append(arabicVal);
      sbar.append("</font>]<br/></font>");
    }
    
    sbar.append("</body>\n</html>");
    
    final String sbarstr = sbar.toString();
    
    // ============================================================
    // BUTON PANELI (NORTH) - ArabicBtn + OpenBtn
    // ============================================================
    JPanel northPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
    
    JButton arabicBtn = ModernComponentFactory.createPrimaryButton("Arabic/Farsi Char Guide");
    arabicBtn.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent evt) {
          mathTextPane.setContentType("text/html");
          mathTextPane.setText(sbarstr);
        }
    });
    northPanel.add(arabicBtn);
    
    JButton openBtn = ModernComponentFactory.createPrimaryButton("Open File");
    openBtn.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent evt) {
          int rep = objTextChooser.showOpenDialog(mathPanel);
          if (rep != JFileChooser.APPROVE_OPTION) return;
          File file = objTextChooser.getSelectedFile();
          if (file == null) return;
          
          try {
            String content = Utilities.readFileToString(file);
            mathTextPane.setContentType("text/plain");
            mathTextPane.setText(content);
            mathTextPane.setCaretPosition(0);
            } catch (IOException ioe) {
            ioe.printStackTrace();
            JOptionPane.showMessageDialog(mathPanel,
              "Error reading file: " + ioe.getMessage(),
            "File Error", JOptionPane.ERROR_MESSAGE);
          }
        }
    });
    northPanel.add(openBtn);
    
    JButton showImageBtn = ModernComponentFactory.createPrimaryButton("Show Image");
    showImageBtn.addActionListener(new ActionListener() {
        @Override
        public void actionPerformed(ActionEvent e) {
          // Open the dialog using the existing class variable imajjfc, centered on renderPanel
          int result = imageChooser.showOpenDialog(renderPanel);
          
          if (result == JFileChooser.APPROVE_OPTION) {
            final File selectedFile = imageChooser.getSelectedFile();
            
            try {
              // Read the selected image into memory
              final BufferedImage img = ImageIO.read(selectedFile);
              
              if (img != null) {
                // Safe UI update using traditional anonymous Runnable instance instead of lambdas
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                      // Create an independent window for the rendered image
                      JFrame imageFrame = new JFrame("Ray Tracer View: " + selectedFile.getName());
                      
                      // Ensure closing this window does not terminate the main application
                      imageFrame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                      
                      // Wrap the image into a label and add scroll bars for large resolutions
                      JLabel imageLabel = new JLabel(new ImageIcon(img));
                      JScrollPane scrollPane = new JScrollPane(imageLabel);
                      
                      imageFrame.add(scrollPane);
                      imageFrame.pack(); // Adjust window size to match the image dimensions
                      imageFrame.setLocationRelativeTo(renderPanel); // Center the new frame relative to the renderPanel
                      imageFrame.setVisible(true);
                    }
                });
                } else {
                //JOptionPane.showMessageDialog(renderPanel, "The selected file is not a valid image!", "Error", JOptionPane.ERROR_MESSAGE);
              }
              } catch (Exception ex) {
              //JOptionPane.showMessageDialog(renderPanel, "An error occurred while loading the image: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
              ex.printStackTrace();
            }
          }
        }
    });
    northPanel.add(showImageBtn);
    
    mathPanel.add("North", northPanel);
    
    // ============================================================
    // CALCULATE & SAVE PANELI (SOUTH)
    // ============================================================
    JPanel southPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
    
    JButton calculateBtn = ModernComponentFactory.createPrimaryButton("Calculate");
    calculateBtn.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent e) {
          try {
            Point3 objectPos = new Point3(Utilities.parseDouble(txField.getText()),
              Utilities.parseDouble(tyField.getText()),
            Utilities.parseDouble(tzField.getText()));
            if (camera == null) camera = new Camera();
            Point3 cameraPos = camera.getCameraPosition();
            
            Point3 lightPos = new Point3(5, 5, 5);
            final int lsize = Utilities.lights.size();
            for (int i = 0; i < lsize; i++) {
              if (Utilities.lights.get(i) instanceof MuratPointLight) {
                lightPos = Utilities.lights.get(i).getPosition();
                break;
              }
            }
            
            String baseColor = "0xFF0000FF";
            double fadeFactor = 0.03;
            double tempFactor = 0.04;
            
            String input = GuiUtil.showInputDialogAndRestoreFocus(renderPanel,
              Utilities.FADEVALS,
              Utilities.DEFFADES,
            JOptionPane.QUESTION_MESSAGE);
            if (input != null) {
              String[] fields = input.split(":");
              if (fields != null) {
                if (fields.length >= 3) {
                  baseColor = fields[0];
                  fadeFactor = Utilities.parseDouble(fields[1]);
                  tempFactor = Utilities.parseDouble(fields[2]);
                }
              }
            } else return;
            
            String shapeName = (String)(shapeCombo.getSelectedItem());
            java.util.Map<String, Object> mymap = DepthCalculator.calculateMaterialProperties(
            objectPos, cameraPos, lightPos, baseColor, fadeFactor, tempFactor);
            String result = DepthCalculator.generateOutputString(
              shapeName, objectPos, baseColor, cameraPos, lightPos,
            fadeFactor, tempFactor, mymap);
            mathTextPane.setContentType("text/html");
            mathTextPane.setText(result);
            mathTextPane.setCaretPosition(0);
            } catch (NumberFormatException nfe) {
            nfe.printStackTrace();
            return;
          }
        }
    });
    southPanel.add(calculateBtn);
    
    JButton saveBtnMath = ModernComponentFactory.createPrimaryButton("Save File");
    saveBtnMath.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent evt) {
          int rep = textChooser.showSaveDialog(mathPanel);
          if (rep != JFileChooser.APPROVE_OPTION) return;
          File file = textChooser.getSelectedFile();
          if (file == null) return;
          
          // .txt uzantısı yoksa ekle
          String path = file.getPath();
          if (!path.toLowerCase().endsWith(".txt")) {
            file = new File(path + ".txt");
          }
          
          try {
            String content = mathTextPane.getText();
            Utilities.writeStringToFile(file, content);
            JOptionPane.showMessageDialog(mathPanel,
              "File saved successfully: " + file.getName(),
            "Save Complete", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException ioe) {
            ioe.printStackTrace();
            JOptionPane.showMessageDialog(mathPanel,
              "Error saving file: " + ioe.getMessage(),
            "File Error", JOptionPane.ERROR_MESSAGE);
          }
        }
    });
    southPanel.add(saveBtnMath);
    
    mathPanel.add("South", southPanel);
    
    tabbedPane.addTab("Render", createRenderTab());
    tabbedPane.addTab("Text", createTextTab());
    tabbedPane.addTab("Math", mathPanel);
    tabbedPane.addTab("Animation", createAnimTab());
    tabbedPane.addTab("Camera", createCameraTab());
    tabbedPane.addTab("Lights", createLightsTab());
    tabbedPane.addTab("Shapes", createShapesTab());
    tabbedPane.addTab("Exit", eBtn);
    
    add(tabbedPane);
    
    camera.setCameraPosition(new Point3(0, 0, 5));
    camera.setLookAt(new Point3(0, 0, 0));
    camera.setUpVector(new Vector3(0, 1, 0));
    camera.setFov(60.0);
    
    camera.setOrthographic(false);
    camera.setReflective(true);
    camera.setRefractive(true);
    camera.setShadowsEnabled(true);
    
    reflcbox.setSelected(true);
    refrcbox.setSelected(true);
    shadowcbox.setSelected(true);
    selfshadowcbox.setSelected(false);
    usebgcbox.setSelected(false);
    
    //Utilities.lights.add(new MuratAmbientLight(0xFFFFFFFF, 1.0));
    //Utilities.lights.add(new MuratPointLight(new Point3(2, 5, 2), 0xFFFFFFFF, 1.0));
    
    File dirx = new File("scenes");
    if (!dirx.exists()) {
      dirx.mkdir();
    }
    
    dirx = new File("mesh");
    if (!dirx.exists()) {
      dirx.mkdir();
    }
    
    dirx = new File("images");
    if (!dirx.exists()) {
      dirx.mkdir();
    }
    
    Utilities.setPane(renderPanel);
    
    generateFirstScene();
    
    //addWindowFocusListener(new WindowAdapter() {});
  } //End of Constructor
  
  final private void generateFirstScene() {
    // 1. Scene creation
    Scene scene = new Scene();
    
    // 2. Ray tracer config (scene, width, height, backgroundColor)
    MuratRayTracer rayTracer = new MuratRayTracer(scene, 800, 600, 0xFF0000FF);
    
    // 3. Camera setup
    if (camera == null) {
      camera = new Camera();
    }
    
    //Camera camera = new Camera();
    camera.setCameraPosition(new Point3(0, 1, 5));
    camera.setLookAt(new Point3(0, 0, -5));
    camera.setUpVector(new Vector3(0, 1, 0));
    camera.setFov(60.0);
    camera.setOrthographic(false);
    camera.setReflective(true);
    camera.setRefractive(true);
    camera.setShadowsEnabled(true);
    camera.setMaxRecursionDepth(2);
    camera.setSupersamplingGrid(1);
    camera.setSelfShadowsEnabled(false);
    camera.setUseBackgroundColor(false);
    
    camPosField.setText("0.000, 1.000, 5.000");
    camLookField.setText("0.000, 0.000, -5.000");
    camUpField.setText("0.000, 1.000, 0.000");
    fovField.setText("60.0");
    depthField.setText("2");
    ssGridField.setText("1");
    reflcbox.setSelected(true);
    refrcbox.setSelected(true);
    shadowcbox.setSelected(true);
    selfshadowcbox.setSelected(false);
    usebgcbox.setSelected(false);
    
    rayTracer.setCamera(camera);
    
    // 4. Lighting
    Light amb = new MuratAmbientLight(0xFFFFFFFF, 1);
    Light pnt = new MuratPointLight(new Point3(2, 5, 2), 0xFFFFFFFF, 1.0);
    
    scene.addLight(amb);
    scene.addLight(pnt);
    
    Utilities.lights.add(amb);
    Utilities.lights.add(pnt);
    
    EMShape ground = new Plane(new Point3(0, 0, 0), new Vector3(0, 1, 0));
    ground.setTransform(Matrix4.translate(new Vector3(0, -2, 0)));
    ground.setMaterial(new CheckerboardMaterial(
        0xFFFFFFFF,        // color1 - White
        0xFFFF0000,        // color2 - Red
        1.0,               // size - tile size
        0.4,               // ambientCoeff
        0.7,               // diffuseCoeff
        0.2,               // specularCoeff
        32.0,              // shininess
        0xFFFFFFFF,        // specularColor - White
        0.0,               // reflectivity
        1.0,               // ior
        0.0,               // transparency
        ground.getInverseTransform()
    ));
    ground.setVisible(true);
    ground.setShadowEnable(false);
    scene.addShape(ground);
    Utilities.shapes.add(ground);
    
    // 6. Rendering
    //System.out.println("\n=== RENDERING STARTED ===");
    //long startTime = System.currentTimeMillis();
    BufferedImage renderedImage = rayTracer.render();
    //long endTime = System.currentTimeMillis();
    //System.out.println("Rendering completed in " + (endTime - startTime) + " ms.");
    
    renderPanel.setBufferedImage(renderedImage);
    renderImage = renderedImage;
    
    return;
  }
  
  private JPanel createRenderTab() {
    JPanel panel = new JPanel(new BorderLayout());
    
    renderBtn.setMnemonic(KeyEvent.VK_R);
    renderBtn.setToolTipText("ALT+R");
    renderBtn.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent e) {
          if (processing) return;
          
          processing = true;
          renderBtn.setEnabled(false);
          fromFileBtn.setEnabled(false);
          fromObjBtn.setEnabled(false);
          saveBtn.setEnabled(false);
          startBtn.setEnabled(false);
          generateSceneImagesButton.setEnabled(false);
          
          new Thread(new Runnable() {
              @Override
              public void run() {
                try {
                  renderScene();
                  fantasmaButton.doClick();
                  } finally {
                  SwingUtilities.invokeLater(new Runnable() {
                      @Override
                      public void run() {
                        processing = false;
                        renderBtn.setEnabled(true);
                        fromFileBtn.setEnabled(true);
                        fromObjBtn.setEnabled(true);
                        saveBtn.setEnabled(true);
                        startBtn.setEnabled(true);
                        generateSceneImagesButton.setEnabled(true);
                        fantasmaButton.doClick();
                      }
                  });
                }
              }
          }).start();
        }
    });
    
    fromFileBtn.setMnemonic(KeyEvent.VK_J);
    fromFileBtn.setToolTipText("ALT+J");
    fromFileBtn.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent e) {
          if (processing) return;
          
          processing = true;
          renderBtn.setEnabled(false);
          fromFileBtn.setEnabled(false);
          fromObjBtn.setEnabled(false);
          saveBtn.setEnabled(false);
          startBtn.setEnabled(false);
          generateSceneImagesButton.setEnabled(false);
          
          new Thread(new Runnable() {
              @Override
              public void run() {
                try {
                  int rep = textChooser.showOpenDialog(renderPanel);
                  if (rep != JFileChooser.APPROVE_OPTION) return;
                  File file = textChooser.getSelectedFile();
                  if (file.getName().toLowerCase().endsWith(".txt") == false) return;
                  
                  double startMS = (double)(System.currentTimeMillis());
                  
                  SceneParser parser = new SceneParser();
                  BufferedImage fimg = parser.renderScene(file);
                  renderPanel.setBufferedImage(fimg);
                  renderImage = fimg;
                  
                  double endMS = (double)(System.currentTimeMillis());
                  double ptime = (endMS - startMS) / MILD;
                  System.out.println("\nRender time: " + ptime + " sn.\n");
                  
                  Camera sceneCamera = parser.getCamera();
                  
                  Point3 pc = sceneCamera.getCameraPosition();
                  camPosField.setText("" + pc.x + ", " + pc.y + ", " + pc.z + "");
                  
                  pc = sceneCamera.getLookAt();
                  camLookField.setText("" + pc.x + ", " + pc.y + ", " + pc.z + "");
                  
                  Vector3 up = sceneCamera.getUpVector();
                  camUpField.setText("" + up.x + ", " + up.y + ", " + up.z + "");
                  
                  fovField.setText("" + sceneCamera.getFov());
                  depthField.setText("" + sceneCamera.getMaxRecursionDepth());
                  ssGridField.setText("" + sceneCamera.getSupersamplingGrid());
                  widthField.setText("" + parser.getWidth());
                  heightField.setText("" + parser.getHeight());
                  
                  int bg = parser.getBackgroundColor();
                  bgColorField.setText(String.format("0x%08X", bg));
                  
                  boolean cxrefl = sceneCamera.isReflective();
                  boolean cxrefr = sceneCamera.isRefractive();
                  boolean cxshdw = sceneCamera.isShadowsEnabled();
                  boolean cxshdf = sceneCamera.isSelfShadowsEnabled();
                  boolean cxusbg = sceneCamera.isUseBackgroundColor();
                  
                  reflcbox.setSelected(cxrefl);
                  refrcbox.setSelected(cxrefr);
                  shadowcbox.setSelected(cxshdw);
                  selfshadowcbox.setSelected(cxshdf);
                  usebgcbox.setSelected(cxusbg);
                  
                  Utilities.shapes.clear();
                  Utilities.shapes = parser.getSceneShapes();
                  
                  Utilities.lights.clear();
                  Utilities.lights = parser.getSceneLights();
                  
                  Utilities.textInfos.clear();
                  Utilities.textInfos = parser.getTextAddInfos();
                  
                  applyCameraSettings();
                  
                  renderPanel.repaint();
                  } catch (Exception ioe) {
                  ioe.printStackTrace();
                  } finally {
                  SwingUtilities.invokeLater(new Runnable() {
                      @Override
                      public void run() {
                        processing = false;
                        renderBtn.setEnabled(true);
                        fromFileBtn.setEnabled(true);
                        fromObjBtn.setEnabled(true);
                        saveBtn.setEnabled(true);
                        startBtn.setEnabled(true);
                        generateSceneImagesButton.setEnabled(true);
                        fantasmaButton.doClick();
                      }
                  });
                }
              }
          }).start();
        }
    });
    
    fromObjBtn.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent e) {
          if (processing) {
            return;
          }
          
          processing = true;
          renderBtn.setEnabled(false);
          fromFileBtn.setEnabled(false);
          fromObjBtn.setEnabled(false);
          saveBtn.setEnabled(false);
          startBtn.setEnabled(false);
          generateSceneImagesButton.setEnabled(false);
          
          new Thread(new Runnable() {
              @Override
              public void run() {
                try {
                  int rep = objChooser.showOpenDialog(renderPanel);
                  if (rep != JFileChooser.APPROVE_OPTION) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                          processing = false;
                          renderBtn.setEnabled(true);
                          fromFileBtn.setEnabled(true);
                          fromObjBtn.setEnabled(true);
                          saveBtn.setEnabled(true);
                          startBtn.setEnabled(true);
                          generateSceneImagesButton.setEnabled(true);
                        }
                    });
                    return;
                  }
                  
                  File file = objChooser.getSelectedFile();
                  if (!file.getName().toLowerCase().endsWith(".obj")) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                          JOptionPane.showMessageDialog(renderPanel,
                          "Please select an .obj file!");
                          processing = false;
                          renderBtn.setEnabled(true);
                          fromFileBtn.setEnabled(true);
                          fromObjBtn.setEnabled(true);
                          saveBtn.setEnabled(true);
                          startBtn.setEnabled(true);
                          generateSceneImagesButton.setEnabled(true);
                        }
                    });
                    return;
                  }
                  
                  System.out.println("=== LOADING OBJ FILE ===");
                  System.out.println("File: " + file.getAbsolutePath());
                  
                  SceneParser parser = new SceneParser();
                  java.util.List<EMShape> loadedShapes = parser.loadMeshesFromObj(file);
                  
                  System.out.println("Found " + loadedShapes.size() + " shapes in OBJ file");
                  
                  if (loadedShapes.isEmpty()) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                          JOptionPane.showMessageDialog(renderPanel,
                          "No shapes found in OBJ file!");
                          processing = false;
                          renderBtn.setEnabled(true);
                          fromFileBtn.setEnabled(true);
                          fromObjBtn.setEnabled(true);
                          saveBtn.setEnabled(true);
                          startBtn.setEnabled(true);
                          generateSceneImagesButton.setEnabled(true);
                        }
                    });
                    return;
                  }
                  
                  Utilities.shapes.clear();
                  Utilities.textInfos.clear();
                  
                  final int losize = loadedShapes.size();
                  
                  for (int i = 0; i < losize; i++) {
                    EMShape shape = loadedShapes.get(i);
                    
                    System.out.println("Processing shape " + (i + 1) +"/" + losize + ": " +
                    shape.getName() + " (" + shape.getClass().getSimpleName() + ")");
                    
                    Material material = shape.getMaterial();
                    if (material == null) {
                      System.out.println("  No material found, using default");
                      material = new AmberMaterial();
                      shape.setMaterial(material);
                      } else {
                      System.out.println("  Material: " + material.getClass().getSimpleName());
                    }
                    
                    Matrix4 T = shape.getTransform();
                    if (T == null) {
                      System.out.println("  No transform found, creating identity");
                      T = Matrix4.identity();
                      shape.setTransform(T);
                    }
                    
                    if (material != null) {
                      material.setObjectTransform(T.inverse());
                    }
                    
                    String name = shape.getName();
                    if (name == null || name.equals("mesh") || name.equals("shape")) {
                      String fileName = file.getName();
                      int dotIndex = fileName.lastIndexOf(".");
                      if (dotIndex > 0) {
                        fileName = fileName.substring(0, dotIndex);
                      }
                      shape.setName(fileName + "_" + i);
                      System.out.println("  Set name: " + shape.getName());
                    }
                    
                    Utilities.shapes.add(shape);
                    System.out.println("  Added to scene");
                  }
                  
                  System.out.println("Total shapes in scene: " + Utilities.shapes.size());
                  
                  if (Utilities.shapes.isEmpty()) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                          JOptionPane.showMessageDialog(renderPanel,
                          "No valid shapes to render!");
                          processing = false;
                          renderBtn.setEnabled(true);
                          fromFileBtn.setEnabled(true);
                          fromObjBtn.setEnabled(true);
                          saveBtn.setEnabled(true);
                          startBtn.setEnabled(true);
                          generateSceneImagesButton.setEnabled(true);
                        }
                    });
                    return;
                  }
                  
                  renderScene();
                  
                  SwingUtilities.invokeLater(new Runnable() {
                      @Override
                      public void run() {
                        JOptionPane.showMessageDialog(renderPanel,
                          "Successfully loaded " + Utilities.shapes.size() + " shape(s) from OBJ",
                          "Load Complete",
                        JOptionPane.INFORMATION_MESSAGE);
                      }
                  });
                  
                  System.out.println("=== OBJ LOAD COMPLETE ===");
                  
                  } catch (Exception ex) {
                  ex.printStackTrace();
                  
                  final String errorMsg = ex.getMessage();
                  SwingUtilities.invokeLater(new Runnable() {
                      @Override
                      public void run() {
                        JOptionPane.showMessageDialog(renderPanel,
                          "Error loading OBJ:\n" + errorMsg,
                          "Load Error",
                        JOptionPane.ERROR_MESSAGE);
                      }
                  });
                  
                  } finally {
                  SwingUtilities.invokeLater(new Runnable() {
                      @Override
                      public void run() {
                        processing = false;
                        renderBtn.setEnabled(true);
                        fromFileBtn.setEnabled(true);
                        fromObjBtn.setEnabled(true);
                        saveBtn.setEnabled(true);
                        startBtn.setEnabled(true);
                        generateSceneImagesButton.setEnabled(true);
                        fantasmaButton.doClick();
                      }
                  });
                }
              }
          }).start();
        }
    });
    
    saveBtn.setMnemonic(KeyEvent.VK_S);
    saveBtn.setToolTipText("ALT+S");
    saveBtn.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent e) {
          saveScene();
        }
    });
    
    JButton exit2Btn = ModernComponentFactory.createPrimaryButton("Exit");
    exit2Btn.setMnemonic(KeyEvent.VK_W);
    exit2Btn.setToolTipText("ALT+W");
    exit2Btn.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent e) {
          System.exit(0);
        }
    });
    
    JPanel xpanel = new JPanel(new GridLayout(0, 5, 0, 5));
    xpanel.add(renderBtn);
    xpanel.add(fromFileBtn);
    xpanel.add(fromObjBtn);
    xpanel.add(saveBtn);
    xpanel.add(exit2Btn);
    
    panel.add(xpanel, BorderLayout.SOUTH);
    //panel.add(renderPanel, BorderLayout.CENTER);
    JScrollPane scrollPane = new JScrollPane(renderPanel);
    //scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
    //scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
    panel.add(scrollPane, BorderLayout.CENTER);
    return panel;
  }
  
  private JPanel createAnimTab() {
    JPanel panel = new JPanel(new GridLayout(0, 2, 5, 5));
    panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
    
    panel.add(ModernComponentFactory.createFormLabel("Image/Frame Count:"));
    panel.add(countField);
    panel.add(ModernComponentFactory.createFormLabel("SumSub Camera Anim Pos:"));
    panel.add(camSumSubField);
    
    startBtn.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent e) {
          if (processing) return;
          
          processing = true;
          isCancelledAnimation = false;
          renderBtn.setEnabled(false);
          fromFileBtn.setEnabled(false);
          fromObjBtn.setEnabled(false);
          saveBtn.setEnabled(false);
          startBtn.setEnabled(false);
          generateSceneImagesButton.setEnabled(false);
          
          new Thread(new Runnable() {
              @Override
              public void run() {
                try {
                  renderAnimScene();
                  } catch (Exception e) {
                  e.printStackTrace();
                  } finally {
                  SwingUtilities.invokeLater(new Runnable() {
                      @Override
                      public void run() {
                        processing = false;
                        renderBtn.setEnabled(true);
                        fromFileBtn.setEnabled(true);
                        fromObjBtn.setEnabled(true);
                        saveBtn.setEnabled(true);
                        startBtn.setEnabled(true);
                        generateSceneImagesButton.setEnabled(true);
                        isCancelledAnimation = true;
                        fantasmaButton.doClick();
                      }
                  });
                }
              }
          }).start();
        }
    });
    panel.add(startBtn);
    
    JButton cancelBtn = ModernComponentFactory.createPrimaryButton("Cancel");
    cancelBtn.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent e) {
          try {
            isCancelledAnimation = true;
            } finally {
            SwingUtilities.invokeLater(new Runnable() {
                @Override
                public void run() {
                  isCancelledAnimation = true;
                }
            });
          }
        }
    });
    panel.add(cancelBtn);
    
    generateSceneImagesButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent evt) {
          if (processing) return;
          
          isCancelledAnimation = false;
          processing = true;
          renderBtn.setEnabled(false);
          fromFileBtn.setEnabled(false);
          fromObjBtn.setEnabled(false);
          saveBtn.setEnabled(false);
          startBtn.setEnabled(false);
          generateSceneImagesButton.setEnabled(false);
          
          new Thread(new Runnable() {
              @Override
              public void run() {
                try {
                  int rep = textChooser.showOpenDialog(renderPanel);
                  if (rep != JFileChooser.APPROVE_OPTION) return;
                  File file = textChooser.getSelectedFile();
                  if (file.getName().toLowerCase().endsWith(".txt") == false) return;
                  
                  File dir = new File(file.getParent());
                  if (dir == null) {
                    System.out.println("Null dir...");
                    return;
                  }
                  
                  if (dir.isDirectory() == false) {
                    System.out.println("Is not a directory...");
                    return;
                  }
                  
                  File[] files = dir.listFiles();
                  java.util.Arrays.sort(files);
                  final int len = files.length;
                  File sfile = null;
                  String name = "";
                  File mfile = null;
                  File imfi = new File("images");
                  if (imfi.exists() == false) imfi.mkdir();
                  
                  String istr = "";
                  for (int i = 0; i < len; i++) {
                    if (isCancelledAnimation) {
                      istr = ("Cancelled Generate from dir Animation.");
                      System.out.println(istr);
                      break;
                    }
                    
                    sfile = files[i];
                    name = sfile.getName().toLowerCase();
                    if(name.endsWith(".txt") == false) continue;
                    
                    mfile = new File("images/" + (sfile.getName().replace(".txt", ".png")));
                    
                    SceneParser parser = new SceneParser();
                    BufferedImage fimg = parser.renderScene(sfile);
                    renderPanel.setBufferedImage(fimg);
                    renderImage = fimg;
                    
                    Utilities.shapes.clear();
                    Utilities.shapes = parser.getSceneShapes();
                    
                    Utilities.lights.clear();
                    Utilities.lights = parser.getSceneLights();
                    
                    Utilities.textInfos.clear();
                    Utilities.textInfos = parser.getTextAddInfos();
                    
                    renderPanel.repaint();
                    
                    ImageIO.write(renderImage, "PNG", mfile);
                    istr = ("Generated: " + (i+1) + "/" + len + "; images/" + mfile.getName());
                    System.out.println(istr);
                  }
                  } catch (Exception ioe) {
                  ioe.printStackTrace();
                  } finally {
                  SwingUtilities.invokeLater(new Runnable() {
                      @Override
                      public void run() {
                        isCancelledAnimation = false;
                        processing = false;
                        renderBtn.setEnabled(true);
                        fromFileBtn.setEnabled(true);
                        fromObjBtn.setEnabled(true);
                        saveBtn.setEnabled(true);
                        startBtn.setEnabled(true);
                        generateSceneImagesButton.setEnabled(true);
                        fantasmaButton.doClick();
                      }
                  });
                }
              }
          }).start();
        }
    });
    panel.add(generateSceneImagesButton);
    panel.add(ModernComponentFactory.createFormLabel(""));
    
    return panel;
  }
  
  private JPanel createCameraTab() {
    JPanel panel = new JPanel(new GridLayout(0, 2, 6, 2));
    panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
    
    panel.add(ModernComponentFactory.createFormLabel("Image Width:"));
    panel.add(widthField);
    panel.add(ModernComponentFactory.createFormLabel("Image Height:"));
    panel.add(heightField);
    panel.add(ModernComponentFactory.createFormLabel("BG Color (0xAARRGGBB):"));
    panel.add(bgColorField);
    panel.add(ModernComponentFactory.createFormLabel("FOV (deg):"));
    panel.add(fovField);
    panel.add(ModernComponentFactory.createFormLabel("Depth:"));
    panel.add(depthField);
    panel.add(ModernComponentFactory.createFormLabel("SSGrid:"));
    panel.add(ssGridField);
    panel.add(ModernComponentFactory.createFormLabel("Camera Pos (x,y,z):"));
    panel.add(camPosField);
    panel.add(ModernComponentFactory.createFormLabel("Look At (x,y,z):"));
    panel.add(camLookField);
    panel.add(ModernComponentFactory.createFormLabel("Up Vector (x,y,z):"));
    panel.add(camUpField);
    panel.add(reflcbox);
    panel.add(refrcbox);
    panel.add(shadowcbox);
    panel.add(selfshadowcbox);
    panel.add(usebgcbox);
    
    JButton applyBtn = ModernComponentFactory.createPrimaryButton("Apply Settings");
    applyBtn.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent e) {
          applyCameraSettings();
        }
    });
    JLabel xylbl = ModernComponentFactory.createFormLabel("Double click on renderPanel for xy info.");
    xylbl.setForeground(Color.orange.darker());
    xylbl.setFont(new Font("Arial", 3, 20));
    panel.add(xylbl);
    panel.add(ModernComponentFactory.createFormLabel(""));
    panel.add(applyBtn);
    
    return panel;
  }
  
  /**
   * Creates the "Text" tab panel, allowing the user to overlay custom text
   * onto the rendered image at a given (x, y) position, with configurable
   * font family, style, size, color and rotation angle. Includes an undo
   * option to remove the last added text overlay.
   *
   * @return the fully configured text tab panel
   */
  private JPanel createTextTab() {
    JPanel panel = new JPanel(new GridLayout(0, 2, 6, 2));
    panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
    
    // X / Y coordinates where the text will be drawn on the image
    final JTextField icoordField = ModernComponentFactory.createTextField("textures/rose.png, 0, 0, 256, 256");
    final JTextField textXField = ModernComponentFactory.createTextField("0");
    final JTextField textYField = ModernComponentFactory.createTextField("0");
    panel.add(ModernComponentFactory.createFormLabel("Image Coordinates:"));
    panel.add(icoordField);
    panel.add(ModernComponentFactory.createFormLabel("X Coordinate:"));
    panel.add(textXField);
    panel.add(ModernComponentFactory.createFormLabel("Y Coordinate:"));
    panel.add(textYField);
    
    // Text content to be drawn
    final JTextField textContentField = ModernComponentFactory.createTextField("Hello");
    panel.add(ModernComponentFactory.createFormLabel("Text:"));
    panel.add(textContentField);
    
    // Font family - populated from all fonts available on the system
    String[] fontFamilies = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
    final JComboBox<String> fontFamilyCombo = ModernComponentFactory.createComboBox(fontFamilies);
    fontFamilyCombo.setSelectedItem("Arial");
    panel.add(ModernComponentFactory.createFormLabel("Font Family:"));
    panel.add(fontFamilyCombo);
    
    // Font style selection
    final JComboBox<String> fontStyleCombo = ModernComponentFactory.createComboBox(
    new String[] { "Plain", "Bold", "Italic", "Bold Italic" });
    panel.add(ModernComponentFactory.createFormLabel("Font Style:"));
    panel.add(fontStyleCombo);
    
    // Font size
    final JTextField fontSizeField = ModernComponentFactory.createTextField("24");
    panel.add(ModernComponentFactory.createFormLabel("Font Size:"));
    panel.add(fontSizeField);
    
    // Rotation angle in degrees (can be negative, e.g. -45 for a downward tilt)
    final JTextField rotationField = ModernComponentFactory.createTextField("0");
    panel.add(ModernComponentFactory.createFormLabel("Rotation (deg):"));
    panel.add(rotationField);
    
    // Font color picker - updates the shared class-level selectedTextColor array
    final JButton textColorButton = ModernComponentFactory.createPrimaryButton("Choose Color");
    textColorButton.setBackground(selectedTextColor[0]);
    textColorButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent e) {
          Color chosen = JColorChooser.showDialog(
          renderPanel, "Choose Text Color", selectedTextColor[0]);
          if (chosen != null) {
            selectedTextColor[0] = chosen;
            textColorButton.setBackground(chosen);
          }
        }
    });
    panel.add(ModernComponentFactory.createFormLabel("Font Color:"));
    panel.add(textColorButton);
    
    // "Add Text" button - draws the configured text onto the current rendered image
    JButton addTextBtn = ModernComponentFactory.createPrimaryButton("Add Text");
    addTextBtn.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent e) {
          final BufferedImage mimg = renderPanel.getBufferedImage();
          if (mimg == null) {
            System.out.println("No image to add text to!");
            return;
          }
          
          try {
            ImageCoordinates icoord = Utilities.createImageCoordinates(icoordField.getText());
            int x = Integer.parseInt(textXField.getText().trim());
            int y = Integer.parseInt(textYField.getText().trim());
            String text = textContentField.getText();
            String family = (String) fontFamilyCombo.getSelectedItem();
            int size = Integer.parseInt(fontSizeField.getText().trim());
            double rotationDegrees = Double.parseDouble(rotationField.getText().trim());
            
            String styleSel = (String) fontStyleCombo.getSelectedItem();
            int style;
            if (styleSel.equals("Bold")) style = Font.BOLD;
            else if (styleSel.equals("Italic")) style = Font.ITALIC;
            else if (styleSel.equals("Bold Italic")) style = Font.BOLD | Font.ITALIC;
            else style = Font.PLAIN;
            
            Font font = new Font(family, style, size);
            Color color = selectedTextColor[0];
            
            BufferedImage currentImage = renderPanel.getBufferedImage();
            BufferedImage workingCopy = new BufferedImage(
              currentImage.getWidth(),
              currentImage.getHeight(),
              currentImage.getType()
            );
            Graphics2D g2d = workingCopy.createGraphics();
            g2d.drawImage(currentImage, 0, 0, null);
            g2d.dispose();
            
            TextAddInfo tinfo = new TextAddInfo(icoord, font, color, rotationDegrees, text, x, y);
            tinfo.setOriginalImage(currentImage);
            tinfo.drawText(workingCopy);
            renderPanel.setBufferedImage(workingCopy);
            renderPanel.repaint();
            Utilities.textInfos.add(tinfo);
            
            } catch (Exception exc) {
            exc.printStackTrace();
          }
        }
    });
    
    // "Undo Last Text" button - pops the most recent snapshot off the stack
    // and restores it, effectively removing the last added text overlay.
    JButton undoTextBtn = ModernComponentFactory.createPrimaryButton("Undo Last Text");
    undoTextBtn.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent e) {
          int tsize = Utilities.textInfos.size();
          
          if (tsize < 1) {
            System.out.println("Nothing to undo!");
            return;
          }
          
          Utilities.textInfos.remove(tsize - 1);
          
          tsize = Utilities.textInfos.size();
          if (tsize < 1) {
            System.out.println("All text removed. Please re-render the scene.");
            renderScene();
            return;
          }
          
          TextAddInfo tai = Utilities.textInfos.get(tsize - 1);
          BufferedImage previous = tai.getBufferedImage();
          
          if (previous != null) {
            renderPanel.setBufferedImage(previous);
            renderPanel.repaint();
            } else {
            System.out.println("Unable to restore previous state!");
          }
        }
    });
    
    panel.add(ModernComponentFactory.createFormLabel(""));
    panel.add(addTextBtn);
    panel.add(ModernComponentFactory.createFormLabel(""));
    panel.add(undoTextBtn);
    
    return panel;
  }
  
  private void applyCameraSettings() {
    try {
      width = Integer.parseInt(widthField.getText());
      height = Integer.parseInt(heightField.getText());
      bgColor = Utilities.parseColor(bgColorField.getText());
      double fov = Utilities.parseDouble(fovField.getText());
      int depth = Integer.parseInt(depthField.getText());
      if (depth < 0) {
        depth = 0;
        } else if (depth >= (MuratRayTracer.MAX_DEPTH-1)) {
        depth = (MuratRayTracer.MAX_DEPTH-1);
      } else {}
      depthField.setText(Integer.toString(depth));
      
      int ssg = Integer.parseInt(ssGridField.getText());
      if (ssg < 1) {
        ssg = 1;
        } else if (ssg > 8) {
        ssg = 8;
      } else {}
      ssGridField.setText(Integer.toString(ssg));
      
      Point3 pos = Utilities.parsePoint3(camPosField.getText());
      Point3 look = Utilities.parsePoint3(camLookField.getText());
      Vector3 up = Utilities.parseVector3(camUpField.getText());
      
      camera = new Camera();
      camera.setCameraPosition(pos);
      camera.setLookAt(look);
      camera.setUpVector(up);
      camera.setFov(fov);
      camera.setMaxRecursionDepth(depth);
      camera.setSupersamplingGrid(ssg);
      camera.setReflective(reflcbox.isSelected());
      camera.setRefractive(refrcbox.isSelected());
      camera.setShadowsEnabled(shadowcbox.isSelected());
      camera.setSelfShadowsEnabled(selfshadowcbox.isSelected());
      camera.setUseBackgroundColor(usebgcbox.isSelected());
      } catch (Exception ex) {
      JOptionPane.showMessageDialog(this, "Invalid camera/render setting: " + ex.getMessage());
    }
  }
  
  private JPanel createLightsTab() {
    JPanel panel = new JPanel(new BorderLayout(10, 10));
    panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
    
    lightCombo = ModernComponentFactory.createComboBox(Utilities.LIGHT_TYPES);
    lightCombo.setForeground(Color.GREEN.darker());
    lightCombo.setFont(new Font("Serif", 1, 20));
    JButton addLightBtn = ModernComponentFactory.createPrimaryButton("Add Light");
    
    addLightBtn.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent e) {
          String type = (String) lightCombo.getSelectedItem();
          String template = Utilities.getLightTemplate(type);
          lightParamArea.setText(template);
          int result = GuiUtil.showConfirmDialogAndRestoreFocus(MuratRayTracerGUI.this,
            new JScrollPane(lightParamArea),
            "Edit " + type + " Parameters",
            JOptionPane.OK_CANCEL_OPTION,
          JOptionPane.PLAIN_MESSAGE);
          if (result == JOptionPane.OK_OPTION) {
            Light light = Utilities.createLightFromText(type, lightParamArea.getText());
            if (light != null) {
              Utilities.lights.add(light);
            }
          }
        }
    });
    
    JPanel top = new JPanel();
    top.add(ModernComponentFactory.createFormLabel("Light Type:"));
    top.add(lightCombo);
    top.add(addLightBtn);
    panel.add(top, BorderLayout.NORTH);
    
    JPanel fpanel = new JPanel(new GridLayout(2, 3, 0, 5));
    
    JButton changeColorButton = ModernComponentFactory.createPrimaryButton("Change Color");
    changeColorButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent evt) {
          final int usize = Utilities.lights.size();
          if (usize < 1) return;
          String[] names = new String[usize];
          for (int i = 0; i < usize; i++) {
            names[i] = i + ": " + Utilities.getShortName(Utilities.lights.get(i).toString());
          }
          JList<String> list = new JList<String>(names);
          list.setForeground(Color.ORANGE.darker());
          list.setFont(new Font("Serif", 1, 20));
          list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
          JScrollPane scroll = new JScrollPane(list);
          int resultx = GuiUtil.showConfirmDialogAndRestoreFocus(renderPanel, scroll,
            "Select light for change its color:",
          JOptionPane.OK_CANCEL_OPTION);
          if (resultx != JOptionPane.OK_OPTION) return;
          int selected = list.getSelectedIndex();
          if (selected < 0) {
            JOptionPane.showMessageDialog(renderPanel, "Select a light please!");
            return;
          }
          
          Light light = Utilities.lights.get(selected);
          
          Color selColor = JColorChooser.showDialog(renderPanel, "Select Color", new Color(light.getColor()));
          
          if (selColor == null) return;
          
          light.setColor(selColor.getRGB());
          Utilities.lights.set(selected, light);
          return;
        }
    });
    fpanel.add(changeColorButton);
    
    JButton changeIntensityButton = ModernComponentFactory.createPrimaryButton("Change Intensity");
    changeIntensityButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent evt) {
          final int usize = Utilities.lights.size();
          if (usize < 1) return;
          String[] names = new String[usize];
          for (int i = 0; i < usize; i++) {
            names[i] = i + ": " + Utilities.getShortName(Utilities.lights.get(i).toString());
          }
          JList<String> list = new JList<String>(names);
          list.setForeground(Color.ORANGE.darker());
          list.setFont(new Font("Serif", 1, 20));
          list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
          JScrollPane scroll = new JScrollPane(list);
          int resultx = GuiUtil.showConfirmDialogAndRestoreFocus(renderPanel, scroll,
            "Select light for change its intensity:",
          JOptionPane.OK_CANCEL_OPTION);
          if (resultx != JOptionPane.OK_OPTION) return;
          int selected = list.getSelectedIndex();
          if (selected < 0) {
            JOptionPane.showMessageDialog(renderPanel, "Select a light please!");
            return;
          }
          
          Light light = Utilities.lights.get(selected);
          
          String input = GuiUtil.showInputDialogAndRestoreFocus(renderPanel,
            Utilities.ENTERINTENSITY,
            Double.toString(light.getIntensity()),
          JOptionPane.QUESTION_MESSAGE);
          if (input == null) return;
          
          input = input.trim();
          if (input.length() < 1) return;
          
          double a = 0.0;
          
          try {
            a = Utilities.parseDouble(input);
            } catch (NumberFormatException nfe) {
            nfe.printStackTrace();
            return;
          }
          
          light.setIntensity(a);
          Utilities.lights.set(selected, light);
          return;
        }
    });
    fpanel.add(changeIntensityButton);
    
    JButton changeAnimSettingsButton = ModernComponentFactory.createPrimaryButton("Change Light Anim");
    changeAnimSettingsButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent evt) {
          final int usize = Utilities.lights.size();
          if (usize < 1) return;
          String[] names = new String[usize];
          for (int i = 0; i < usize; i++) {
            names[i] = i + ": " + Utilities.getShortName(Utilities.lights.get(i).toString());
          }
          JList<String> list = new JList<String>(names);
          list.setForeground(Color.ORANGE.darker());
          list.setFont(new Font("Serif", 1, 20));
          list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
          JScrollPane scroll = new JScrollPane(list);
          int resultx = GuiUtil.showConfirmDialogAndRestoreFocus(renderPanel, scroll,
            "Select light for change its animation values:",
          JOptionPane.OK_CANCEL_OPTION);
          if (resultx != JOptionPane.OK_OPTION) return;
          int selected = list.getSelectedIndex();
          if (selected < 0) {
            JOptionPane.showMessageDialog(renderPanel, "Select a light please!");
            return;
          }
          
          Light light = Utilities.lights.get(selected);
          
          String input = GuiUtil.showInputDialogAndRestoreFocus(
            renderPanel,
            "<html><body><font color=\"red\" size=\"5\">Enter inc dec values like this -><p>0.5:-0.5</font></body></html>",
            Utilities.doubleArrayToString(light.getIncDecIntensity(), 2),
            JOptionPane.QUESTION_MESSAGE
          );
          
          if (input == null) return;
          if (input.length() < 3) return;
          if (input.indexOf(":") < 0) return;
          
          String[] split = input.split(":");
          if (split == null) return;
          if (split.length < 2) return;
          
          double a = 0.0;
          double b = 0.0;
          
          try {
            a = Utilities.parseDouble(split[0]);
            b = Utilities.parseDouble(split[1]);
            } catch (NumberFormatException nfe) {
            nfe.printStackTrace();
            a = 0.0;
            b = 0.0;
          }
          
          double[] dbls = new double[] {a, b};
          light.setIncDecIntensity(dbls);
          Utilities.lights.set(selected, light);
          System.out.println("LIGHT WITH NEW ANIM VALS: " + Utilities.lights.get(selected));
          return;
        }
    });
    fpanel.add(changeAnimSettingsButton);
    
    // ============================================================
    // BUTON 1: LIGHT POSITION ANIMATION
    // ============================================================
    JButton changeLightPosButton = ModernComponentFactory.createPrimaryButton("Change Light Pos Anim");
    changeLightPosButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent evt) {
          final int usize = Utilities.lights.size();
          if (usize < 1) return;
          String[] names = new String[usize];
          for (int i = 0; i < usize; i++) {
            names[i] = i + ": " + Utilities.getShortName(Utilities.lights.get(i).toString());
          }
          JList<String> list = new JList<String>(names);
          list.setForeground(Color.ORANGE.darker());
          list.setFont(new Font("Serif", 1, 20));
          list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
          JScrollPane scroll = new JScrollPane(list);
          int resultx = GuiUtil.showConfirmDialogAndRestoreFocus(renderPanel, scroll,
            "Select light for position animation:",
          JOptionPane.OK_CANCEL_OPTION);
          if (resultx != JOptionPane.OK_OPTION) return;
          int selected = list.getSelectedIndex();
          if (selected < 0) {
            JOptionPane.showMessageDialog(renderPanel, "Select a light please!");
            return;
          }
          
          Light light = Utilities.lights.get(selected);
          
          // Check if light supports position
          if (light.getPosition() == null) {
            JOptionPane.showMessageDialog(renderPanel,
            "<html><body><font color='red' size='4'>This light type does not support position animation!</font></body></html>");
            return;
          }
          
          String input = GuiUtil.showInputDialogAndRestoreFocus(
            renderPanel,
            "<html><body><font color=\"red\" size=\"5\">Enter position delta values like this -><p>0.5:-0.3:0.1</font><br>" +
            "<font color=\"blue\" size=\"4\">Format: x_delta : y_delta : z_delta</font></body></html>",
            Utilities.doubleArrayToString(light.getPositionDelta(), 3),
            JOptionPane.QUESTION_MESSAGE
          );
          
          if (input == null) return;
          if (input.length() < 3) return;
          if (input.indexOf(":") < 0) return;
          
          String[] split = input.split(":");
          if (split == null || split.length < 3) {
            JOptionPane.showMessageDialog(renderPanel,
            "<html><body><font color='red' size='4'>Please enter 3 values separated by colon!</font></body></html>");
            return;
          }
          
          double x = 0.0, y = 0.0, z = 0.0;
          try {
            x = Utilities.parseDouble(split[0].trim());
            y = Utilities.parseDouble(split[1].trim());
            z = Utilities.parseDouble(split[2].trim());
            } catch (NumberFormatException nfe) {
            nfe.printStackTrace();
            JOptionPane.showMessageDialog(renderPanel,
            "<html><body><font color='red' size='4'>Invalid number format!</font></body></html>");
            return;
          }
          
          double[] posDelta = new double[] {x, y, z};
          light.setPositionDelta(posDelta);
          Utilities.lights.set(selected, light);
          System.out.println("LIGHT POSITION ANIM UPDATED: " + Utilities.lights.get(selected));
          JOptionPane.showMessageDialog(renderPanel,
          "<html><body><font color='green' size='5'>Position animation set to: [" + x + ", " + y + ", " + z + "]</font></body></html>");
        }
    });
    fpanel.add(changeLightPosButton);
    
    
    // ============================================================
    // BUTON 2: LIGHT COLOR ANIMATION
    // ============================================================
    JButton changeLightColorButton = ModernComponentFactory.createPrimaryButton("Change Light Color Anim");
    changeLightColorButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent evt) {
          final int usize = Utilities.lights.size();
          if (usize < 1) return;
          String[] names = new String[usize];
          for (int i = 0; i < usize; i++) {
            names[i] = i + ": " + Utilities.getShortName(Utilities.lights.get(i).toString());
          }
          JList<String> list = new JList<String>(names);
          list.setForeground(Color.ORANGE.darker());
          list.setFont(new Font("Serif", 1, 20));
          list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
          JScrollPane scroll = new JScrollPane(list);
          int resultx = GuiUtil.showConfirmDialogAndRestoreFocus(renderPanel, scroll,
            "Select light for color animation:",
          JOptionPane.OK_CANCEL_OPTION);
          if (resultx != JOptionPane.OK_OPTION) return;
          int selected = list.getSelectedIndex();
          if (selected < 0) {
            JOptionPane.showMessageDialog(renderPanel, "Select a light please!");
            return;
          }
          
          Light light = Utilities.lights.get(selected);
          
          String input = GuiUtil.showInputDialogAndRestoreFocus(
            renderPanel,
            "<html><body><font color=\"red\" size=\"5\">Enter color delta values like this -><p>0:5:-3:2</font><br>" +
            "<font color=\"blue\" size=\"4\">Format: alpha_delta : red_delta : green_delta : blue_delta</font><br>" +
            "<font color=\"gray\" size=\"3\">Values are clamped to 0-255 range automatically</font></body></html>",
            Utilities.intArrayToString(light.getColorDelta()),
            JOptionPane.QUESTION_MESSAGE
          );
          
          if (input == null) return;
          if (input.length() < 3) return;
          if (input.indexOf(":") < 0) return;
          
          String[] split = input.split(":");
          if (split == null || split.length < 4) {
            JOptionPane.showMessageDialog(renderPanel,
            "<html><body><font color='red' size='4'>Please enter 4 values separated by colon!</font></body></html>");
            return;
          }
          
          int a = 0, r = 0, g = 0, b = 0;
          try {
            a = Integer.parseInt(split[0].trim());
            r = Integer.parseInt(split[1].trim());
            g = Integer.parseInt(split[2].trim());
            b = Integer.parseInt(split[3].trim());
            } catch (NumberFormatException nfe) {
            nfe.printStackTrace();
            JOptionPane.showMessageDialog(renderPanel,
            "<html><body><font color='red' size='4'>Invalid number format! Please enter integers.</font></body></html>");
            return;
          }
          
          int[] colorDelta = new int[] {a, r, g, b};
          light.setColorDelta(colorDelta);
          Utilities.lights.set(selected, light);
          System.out.println("LIGHT COLOR ANIM UPDATED: " + Utilities.lights.get(selected));
          JOptionPane.showMessageDialog(renderPanel,
          "<html><body><font color='green' size='5'>Color animation set to: [" + a + ", " + r + ", " + g + ", " + b + "]</font></body></html>");
        }
    });
    fpanel.add(changeLightColorButton);
    
    JButton clearSelectedLightsBtn = ModernComponentFactory.createPrimaryButton("Clear Selected Lights");
    clearSelectedLightsBtn.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent e) {
          if (Utilities.lights.isEmpty()) return;
          
          StringBuffer sb = new StringBuffer();
          
          final int ssize = Utilities.lights.size();
          
          for (int i = 0; i < ssize; i++) {
            sb.append("" + i + ": " + Utilities.getShortName(Utilities.lights.get(i).toString()) + "\n");
          }
          sb.append("\nPlease enter light numbers separated with comma\nfor remove after ###:\n");
          lightsListArea.setText (sb.toString());
          
          int result = GuiUtil.showConfirmDialogAndRestoreFocus(renderPanel,
            new JScrollPane(lightsListArea),
            "Lights List:",
          JOptionPane.OK_CANCEL_OPTION);
          if (result != JOptionPane.OK_OPTION) return;
          
          String res = lightsListArea.getText();
          int index = res.lastIndexOf("###:");
          if (index < 0) return;
          
          res = (res.substring(index+4)).replaceAll("\n", "").trim();
          if (res.length() < 1) return;
          
          String[] strs = res.split(",");
          int rslen = strs.length;
          
          int[] rs = new int[rslen];
          for (int i = 0; i < rslen; i++) {
            try {
              rs[i] = Integer.parseInt(strs[i]);
              } catch (NumberFormatException nfe) {
              System.out.println("ERROR: " + nfe.getMessage());
              continue;
            }
          }
          
          java.util.Arrays.sort(rs);
          for (int i = rslen-1; i >= 0; i--) {
            System.out.println("Removing: " + rs [i]);
            Utilities.lights.remove(rs[i]);
          }
          
          return;
        }
    });
    fpanel.add(clearSelectedLightsBtn);
    
    JButton clearLastLightBtn = ModernComponentFactory.createPrimaryButton("Clear Last Light");
    clearLastLightBtn.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent e) {
          if (Utilities.lights.isEmpty()) return;
          Utilities.lights.remove(Utilities.lights.size() - 1);
        }
    });
    fpanel.add(clearLastLightBtn);
    
    JButton clearAllLightsBtn = ModernComponentFactory.createPrimaryButton("Clear All Lights");
    clearAllLightsBtn.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent e) {
          Utilities.lights.clear();
        }
    });
    fpanel.add(clearAllLightsBtn);
    
    panel.add(fpanel, BorderLayout.SOUTH);
    
    return panel;
  }
  
  private JPanel createShapesTab() {
    JPanel panel = new JPanel(new BorderLayout(10, 10));
    panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
    
    shapeCombo = ModernComponentFactory.createComboBox(Utilities.SHAPE_TYPES);
    shapeCombo.setFont(new Font("Serif", 1, 20));
    shapeCombo.setForeground(Color.GREEN.darker());
    materialCombo = ModernComponentFactory.createComboBox(Utilities.MATERIAL_TYPES);
    materialCombo.setFont(new Font("Serif", 1, 20));
    materialCombo.setForeground(Color.GREEN.darker());
    
    JButton addShapeBtn = ModernComponentFactory.createPrimaryButton("Add");
    addShapeBtn.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent e) {
          addShape();
        }
    });
    
    JButton clearAllShapesBtn = ModernComponentFactory.createPrimaryButton("Clear");
    clearAllShapesBtn.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent e) {
          if (Utilities.shapes.isEmpty()) return;
          Utilities.shapes.clear();
          Utilities.textInfos.clear();
        }
    });
    
    JPanel top = new JPanel();
    top.add(clearAllShapesBtn);
    top.add(ModernComponentFactory.createFormLabel(""));
    top.add(ModernComponentFactory.createFormLabel("Shape:"));
    top.add(shapeCombo);
    top.add(ModernComponentFactory.createFormLabel("Material:"));
    top.add(materialCombo);
    top.add(addShapeBtn);
    panel.add(top, BorderLayout.NORTH);
    
    // Transform panel
    JPanel transPanel = new JPanel(new GridLayout(3, 4, 5, 5));
    transPanel.add(ModernComponentFactory.createFormLabel("Tx: (+Right)")); transPanel.add(txField);
    transPanel.add(ModernComponentFactory.createFormLabel("Ty: (+Up)")); transPanel.add(tyField);
    transPanel.add(ModernComponentFactory.createFormLabel("Tz: (+Back)")); transPanel.add(tzField);
    transPanel.add(ModernComponentFactory.createFormLabel("Rx:")); transPanel.add(rxField);
    transPanel.add(ModernComponentFactory.createFormLabel("Ry:")); transPanel.add(ryField);
    transPanel.add(ModernComponentFactory.createFormLabel("Rz:")); transPanel.add(rzField);
    transPanel.add(ModernComponentFactory.createFormLabel("Sx:")); transPanel.add(sxField);
    transPanel.add(ModernComponentFactory.createFormLabel("Sy:")); transPanel.add(syField);
    transPanel.add(ModernComponentFactory.createFormLabel("Sz:")); transPanel.add(szField);
    panel.add(transPanel, BorderLayout.CENTER);
    
    JPanel zpanel = new JPanel(new GridLayout(3, 4, 2, 2));
    
    JButton changeShadowButton = ModernComponentFactory.createPrimaryButton("Change Shadow Color");
    changeShadowButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent evt) {
          final int usize = Utilities.shapes.size();
          if (usize < 1) return;
          String[] names = new String[usize];
          for (int i = 0; i < usize; i++) {
            names[i] = i + ": " + (Utilities.shapes.get(i).getNameInfo());
          }
          JList<String> list = new JList<String>(names);
          list.setForeground(Color.ORANGE.darker());
          list.setFont(new Font("Serif", 1, 20));
          list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
          JScrollPane scroll = new JScrollPane(list);
          int resultx = GuiUtil.showConfirmDialogAndRestoreFocus(renderPanel, scroll,
            "Select shape for change its shadow color:",
          JOptionPane.OK_CANCEL_OPTION);
          if (resultx != JOptionPane.OK_OPTION) return;
          int selected = list.getSelectedIndex();
          if (selected < 0) {
            JOptionPane.showMessageDialog(renderPanel, "Select a shape please!");
            return;
          }
          
          EMShape shape = Utilities.shapes.get(selected);
          
          String input = GuiUtil.showInputDialogAndRestoreFocus(renderPanel,
            Utilities.ENTERCOLOR, String.format("0x%08X", shape.getShadowColor()),
          JOptionPane.QUESTION_MESSAGE);
          
          if (input == null) return;
          
          int clr = Utilities.parseColor(input);
          System.out.println("Shadow Color: 0x" + Integer.toHexString(clr));
          shape.setShadowColor(clr);
          
          Utilities.shapes.set(selected, shape);
          return;
        }
    });
    zpanel.add(changeShadowButton);
    
    JButton changeVisibleButton = ModernComponentFactory.createPrimaryButton("Change Visible");
    changeVisibleButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent evt) {
          final int usize = Utilities.shapes.size();
          if (usize < 1) return;
          String[] names = new String[usize];
          for (int i = 0; i < usize; i++) {
            names[i] = i + ": " + (Utilities.shapes.get(i).getNameInfo());
          }
          JList<String> list = new JList<String>(names);
          list.setForeground(Color.ORANGE.darker());
          list.setFont(new Font("Serif", 1, 20));
          list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
          JScrollPane scroll = new JScrollPane(list);
          int resultx = GuiUtil.showConfirmDialogAndRestoreFocus(renderPanel, scroll,
            "Select shape for change its visibility:",
          JOptionPane.OK_CANCEL_OPTION);
          if (resultx != JOptionPane.OK_OPTION) return;
          int selected = list.getSelectedIndex();
          if (selected < 0) {
            JOptionPane.showMessageDialog(renderPanel, "Select a shape please!");
            return;
          }
          
          EMShape shape = Utilities.shapes.get(selected);
          
          String ivis = "";
          
          if (shape.isVisible()) {
            ivis = "0|1:n";
            } else {
            ivis = "0|1:y";
          }
          
          String input = GuiUtil.showInputDialogAndRestoreFocus(renderPanel,
          Utilities.ENTERVISIBILITY, ivis, JOptionPane.QUESTION_MESSAGE);
          
          if (input == null) return;
          input = input.trim();
          if (input.length () < 5) return;
          input = input.toLowerCase();
          
          String[] inputx = input.split(":");
          if (inputx == null) return;
          if (inputx.length < 2) return;
          input = inputx[1];
          
          boolean iscero = inputx[0].startsWith("0");
          
          if (input.startsWith("e") || input.startsWith("y") ||
            input.startsWith("v") || input.startsWith("t")) {
            if (iscero) {
              shape.setVisible(true);
              } else {
              shape.setVisibleSpecial(true);
            }
            } else {
            if (iscero) {
              shape.setVisible(false);
              } else {
              shape.setVisibleSpecial(false);
            }
          }
          
          Utilities.shapes.set(selected, shape);
          return;
        }
    });
    zpanel.add(changeVisibleButton);
    
    JButton changeShadowOnlyButton = ModernComponentFactory.createPrimaryButton("Change Shadow Only");
    changeShadowOnlyButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent evt) {
          final int usize = Utilities.shapes.size();
          if (usize < 1) return;
          String[] names = new String[usize];
          for (int i = 0; i < usize; i++) {
            names[i] = i + ": " + (Utilities.shapes.get(i).getNameInfo());
          }
          JList<String> list = new JList<String>(names);
          list.setForeground(Color.ORANGE.darker());
          list.setFont(new Font("Serif", 1, 20));
          list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
          JScrollPane scroll = new JScrollPane(list);
          int resultx = GuiUtil.showConfirmDialogAndRestoreFocus(renderPanel, scroll,
            "Select shape for change its shadow only:",
          JOptionPane.OK_CANCEL_OPTION);
          if (resultx != JOptionPane.OK_OPTION) return;
          int selected = list.getSelectedIndex();
          if (selected < 0) {
            JOptionPane.showMessageDialog(renderPanel, "Select a shape please!");
            return;
          }
          
          EMShape shape = Utilities.shapes.get(selected);
          
          String evet = "";
          
          if (shape.isShadowOnly()) {
            evet = "n";
            } else {
            evet = "y";
          }
          
          String input = GuiUtil.showInputDialogAndRestoreFocus(renderPanel,
          Utilities.ENTERSHADOWONLY, evet, JOptionPane.QUESTION_MESSAGE);
          
          if (input == null) return;
          input = input.trim();
          if (input.length () < 1) return;
          input = input.toLowerCase();
          
          if (input.startsWith("e") || input.startsWith("y") ||
            input.startsWith("v") || input.startsWith("t")) {
            shape.setShadowOnly(true);
            } else {
            shape.setShadowOnly(false);
          }
          
          Utilities.shapes.set(selected, shape);
          return;
        }
    });
    zpanel.add(changeShadowOnlyButton);
    
    JButton changeShadowEnableButton = ModernComponentFactory.createPrimaryButton("Change Shadow Enable");
    changeShadowEnableButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent evt) {
          final int usize = Utilities.shapes.size();
          if (usize < 1) return;
          String[] names = new String[usize];
          for (int i = 0; i < usize; i++) {
            names[i] = i + ": " + (Utilities.shapes.get(i).getNameInfo());
          }
          JList<String> list = new JList<String>(names);
          list.setForeground(Color.ORANGE.darker());
          list.setFont(new Font("Serif", 1, 20));
          list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
          JScrollPane scroll = new JScrollPane(list);
          int resultx = GuiUtil.showConfirmDialogAndRestoreFocus(renderPanel, scroll,
            "Select shape for change its shadow enable:",
          JOptionPane.OK_CANCEL_OPTION);
          if (resultx != JOptionPane.OK_OPTION) return;
          int selected = list.getSelectedIndex();
          if (selected < 0) {
            JOptionPane.showMessageDialog(renderPanel, "Select a shape please!");
            return;
          }
          
          EMShape shape = Utilities.shapes.get(selected);
          
          String enable = "";
          
          if (shape.isShadowEnable()) {
            enable = "n";
            } else {
            enable = "y";
          }
          
          String input = GuiUtil.showInputDialogAndRestoreFocus(renderPanel,
          Utilities.ENTERSHADOWENABLE, enable, JOptionPane.QUESTION_MESSAGE);
          
          if (input == null) return;
          input = input.trim();
          if (input.length () < 1) return;
          input = input.toLowerCase();
          
          if (input.startsWith("e") || input.startsWith("y") ||
            input.startsWith("v") || input.startsWith("t")) {
            shape.setShadowEnable(true);
            } else {
            shape.setShadowEnable(false);
          }
          
          Utilities.shapes.set(selected, shape);
          return;
        }
    });
    zpanel.add(changeShadowEnableButton);
    
    JButton changeOtherAnimsButton = ModernComponentFactory.createPrimaryButton("Change Other Anims");
    changeOtherAnimsButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent evt) {
          final int usize = Utilities.shapes.size();
          if (usize < 1) return;
          String[] names = new String[usize];
          for (int i = 0; i < usize; i++) {
            names[i] = i + ": " + (Utilities.shapes.get(i).getNameInfo());
          }
          JList<String> list = new JList<String>(names);
          list.setForeground(Color.ORANGE.darker());
          list.setFont(new Font("Serif", 1, 20));
          list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
          JScrollPane scroll = new JScrollPane(list);
          int resultx = GuiUtil.showConfirmDialogAndRestoreFocus(renderPanel, scroll,
            "Select shape for change its other animation info:",
          JOptionPane.OK_CANCEL_OPTION);
          if (resultx != JOptionPane.OK_OPTION) return;
          int selected = list.getSelectedIndex();
          if (selected < 0) {
            JOptionPane.showMessageDialog(renderPanel, "Select a shape please!");
            return;
          }
          
          EMShape shape = Utilities.shapes.get(selected);
          
          String input = GuiUtil.showInputDialogAndRestoreFocus(renderPanel,
            Utilities.ENTEROTHERANIMS, shape.getOtherAnimationInfo(),
          JOptionPane.QUESTION_MESSAGE);
          
          if (input == null) return;
          input = input.trim();
          if (input.length () < 5) return;
          input = input.toLowerCase();
          
          shape.setOtherAnimationInfo(input);
          
          Utilities.shapes.set(selected, shape);
          return;
        }
    });
    zpanel.add(changeOtherAnimsButton);
    
    JButton changeReflectivityButton = ModernComponentFactory.createPrimaryButton("Change Reflect/Refract");
    changeReflectivityButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent evt) {
          final int usize = Utilities.shapes.size();
          if (usize < 1) return;
          String[] names = new String[usize];
          for (int i = 0; i < usize; i++) {
            names[i] = i + ": " + (Utilities.shapes.get(i).getNameInfo());
          }
          JList<String> list = new JList<String>(names);
          list.setForeground(Color.ORANGE.darker());
          list.setFont(new Font("Serif", 1, 20));
          list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
          JScrollPane scroll = new JScrollPane(list);
          int resultx = GuiUtil.showConfirmDialogAndRestoreFocus(renderPanel, scroll,
            "Select shape for change its reflectivity:",
          JOptionPane.OK_CANCEL_OPTION);
          if (resultx != JOptionPane.OK_OPTION) return;
          int selected = list.getSelectedIndex();
          if (selected < 0) {
            JOptionPane.showMessageDialog(renderPanel, "Select a shape please!");
            return;
          }
          
          EMShape shape = Utilities.shapes.get(selected);
          
          String rifi = "";
          
          if (shape.isReflective()) {
            rifi = "0:n";
            } else {
            rifi = "0:y";
          }
          
          String input = GuiUtil.showInputDialogAndRestoreFocus(renderPanel,
          Utilities.ENTERREFR, rifi, JOptionPane.QUESTION_MESSAGE);
          
          if (input == null) return;
          input = input.trim();
          if (input.length () < 3) return;
          if (input.charAt(1) != ':') return;
          input = input.toLowerCase();
          
          char xx = input.charAt(0);
          char yy = input.charAt(2);
          if (yy == 'e' || yy == 'y' ||
            yy == 'v' || yy == 't') {
            if (xx == '0') {
              shape.setReflective(true);
            } else shape.setRefractive(true);
            } else {
            if (xx == '0') {
              shape.setReflective(false);
            } else shape.setRefractive(false);
          }
          
          Utilities.shapes.set(selected, shape);
          return;
        }
    });
    zpanel.add(changeReflectivityButton);
    
    JButton changeBiasButton = ModernComponentFactory.createPrimaryButton("Change BIAS");
    changeBiasButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent evt) {
          final int usize = Utilities.shapes.size();
          if (usize < 1) return;
          String[] names = new String[usize];
          for (int i = 0; i < usize; i++) {
            names[i] = i + ": " + (Utilities.shapes.get(i).getNameInfo());
          }
          JList<String> list = new JList<String>(names);
          list.setForeground(Color.ORANGE.darker());
          list.setFont(new Font("Serif", 1, 20));
          list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
          JScrollPane scroll = new JScrollPane(list);
          int resultx = GuiUtil.showConfirmDialogAndRestoreFocus(renderPanel, scroll,
            "Select shape for change its shadow bias:",
          JOptionPane.OK_CANCEL_OPTION);
          if (resultx != JOptionPane.OK_OPTION) return;
          int selected = list.getSelectedIndex();
          if (selected < 0) {
            JOptionPane.showMessageDialog(renderPanel, "Select a shape please!");
            return;
          }
          
          EMShape shape = Utilities.shapes.get(selected);
          
          String input = GuiUtil.showInputDialogAndRestoreFocus(renderPanel,
            Utilities.ENTERBIAS, Double.toString(shape.getShadowBias()),
          JOptionPane.QUESTION_MESSAGE);
          
          if (input == null) return;
          
          input = input.trim();
          if (input.length () < 1) return;
          
          input = input.replaceAll(" ", "");
          
          double bias = Ray.BIAS;
          
          try {
            bias = Utilities.parseDouble(input);
            } catch (NumberFormatException nfe) {
            nfe.printStackTrace();
            bias = Ray.BIAS;
          }
          
          System.out.println("Shadow Bias: " + bias);
          shape.setShadowBias(bias);
          
          Utilities.shapes.set(selected, shape);
          return;
        }
    });
    zpanel.add(changeBiasButton);
    
    JButton changeMaterialButton = ModernComponentFactory.createPrimaryButton("Change Material");
    changeMaterialButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent evt) {
          final int usize = Utilities.shapes.size();
          if (usize < 1) return;
          String[] names = new String[usize];
          for (int i = 0; i < usize; i++) {
            names[i] = i + ": " + (Utilities.shapes.get(i).getNameInfo());
          }
          JList<String> list = new JList<String>(names);
          list.setForeground(Color.ORANGE.darker());
          list.setFont(new Font("Serif", 1, 20));
          list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
          JScrollPane scroll = new JScrollPane(list);
          int resultx = GuiUtil.showConfirmDialogAndRestoreFocus(renderPanel, scroll,
            "Select shape for change its material:",
          JOptionPane.OK_CANCEL_OPTION);
          if (resultx != JOptionPane.OK_OPTION) return;
          int selected = list.getSelectedIndex();
          if (selected < 0) {
            JOptionPane.showMessageDialog(renderPanel, "Select a shape please!");
            return;
          }
          
          EMShape shape = Utilities.shapes.get(selected);
          final Matrix4 T = shape.getTransform();
          
          String matType = (String) materialCombo.getSelectedItem();
          String matTemplate = "";
          
          if (shape.getMaterial() != null &&
            shape.getMaterial().getClass().getSimpleName().equals(matType)) {
            matTemplate = Utilities.extractMaterialProperties(shape.getMaterial().toString());
            } else if (matType.equals(lastSelectedMaterialType) &&
            lastSelectedMaterialParams != null &&
            !lastSelectedMaterialParams.trim().isEmpty()) {
            matTemplate = Utilities.extractMaterialProperties(lastSelectedMaterialParams);
            } else {
            matTemplate = Utilities.getMaterialTemplate(matType);
          }
          
          materialParamArea.setText(matTemplate);
          
          int result = GuiUtil.showConfirmDialogAndRestoreFocus(renderPanel,
            new JScrollPane(materialParamArea),
            "Edit " + matType + " Parameters",
          JOptionPane.OK_CANCEL_OPTION);
          
          if (result == JOptionPane.OK_OPTION) {
            Material mat = Utilities.createMaterialFromText(matType, materialParamArea.getText());
            if (mat != null) {
              mat.setObjectTransform(T.inverse());
              shape.setMaterial(mat);
              
              // Son seçilen material bilgilerini güncelle
              lastSelectedMaterialType = matType;
              lastSelectedMaterialParams = mat.toString();
              } else {
              System.out.println("Null material, using amber instead...");
              Material mat2 = new AmberMaterial();
              mat2.setObjectTransform(T.inverse());
              shape.setMaterial(mat2);
            }
            } else {
            System.out.println("Cancelled material, using amber instead...");
            Material mat = new AmberMaterial();
            mat.setObjectTransform(T.inverse());
            shape.setMaterial(mat);
          }
          
          Utilities.shapes.set(selected, shape);
          System.out.println("SHAPE WITH NEW MATERIAL: " + shape);
          return;
        }
    });
    zpanel.add(changeMaterialButton);
    
    JButton changeTransformButton = ModernComponentFactory.createPrimaryButton("Change Transform");
    changeTransformButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent evt) {
          final int usize = Utilities.shapes.size();
          if (usize < 1) return;
          String[] names = new String[usize];
          for (int i = 0; i < usize; i++) {
            names[i] = i + ": " + (Utilities.shapes.get(i).getNameInfo());
          }
          JList<String> list = new JList<String>(names);
          list.setForeground(Color.ORANGE.darker());
          list.setFont(new Font("Serif", 1, 20));
          list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
          JScrollPane scroll = new JScrollPane(list);
          int resultx = GuiUtil.showConfirmDialogAndRestoreFocus(renderPanel, scroll,
            "Select shape for change its transform values:",
          JOptionPane.OK_CANCEL_OPTION);
          if (resultx != JOptionPane.OK_OPTION) return;
          int selected = list.getSelectedIndex();
          if (selected < 0) {
            JOptionPane.showMessageDialog(renderPanel, "Select a shape please!");
            return;
          }
          
          EMShape shape = Utilities.shapes.get(selected);
          
          // Mesh shapes cannot be transformed reliably
          if (shape instanceof Mesh) {
            String message = "<html><body style='width: 420px; padding: 15px; background-color: #2D2D2D;'>"
            + "<h2 style='color: #FF6B35; font-family: Arial, sans-serif; margin-bottom: 5px;'>⚠️ Mesh Transform Limitation</h2>"
            + "<hr style='border: 1px solid #FF6B35;'>"
            + "<p style='font-size: 14px; color: #E8E8E8; font-family: Arial, sans-serif;'>"
            + "<b>Mesh</b> shapes cannot be reliably transformed after loading "
            + "due to limitations in the current implementation.</p>"
            + "<p style='font-size: 13px; color: #FFD700; font-family: Arial, sans-serif; font-weight: bold; margin-top: 12px;'>"
            + "💡 Suggested Workarounds:</p>"
            + "<ul style='color: #B0B0B0; font-size: 13px; font-family: Arial, sans-serif; line-height: 1.6;'>"
            + "<li>Apply transform <b style='color: #4FC3F7;'>before</b> loading the mesh</li>"
            + "<li>Use primitive shapes <b style='color: #4FC3F7;'>(Sphere, Box, etc.)</b> for transformable objects</li>"
            + "<li>Export and re-import with desired transform</li>"
            + "</ul>"
            + "<p style='font-size: 12px; color: #888888; font-family: Arial, sans-serif; margin-top: 12px; border-top: 1px solid #444; padding-top: 8px;'>"
            + "⚠️ This limitation is a <b style='color: #FF6B35;'>known issue</b> and may be addressed in future versions.</p>"
            + "</body></html>";
            
            JOptionPane.showMessageDialog(renderPanel, message, "Mesh Transform Not Supported", JOptionPane.WARNING_MESSAGE);
            return;
          }
          
          Object oinput = GuiUtil.showInputDialogAndRestoreFocus(
            renderPanel,
            Utilities.VAL_SHAPE_STR_TR,
            Utilities.USER_INPUT,
            JOptionPane.QUESTION_MESSAGE,
            null,
            null,
            (shape.getTransform()).toBracketString()
          );
          
          String input = "";
          if (oinput != null) {
            input = oinput.toString();
            } else {
            input = null;
          }
          
          if (input == null) return;
          if (input.length() < 12) return;
          if (input.indexOf("[") < 0) return;
          
          String val = Utilities.parseSingleXYZTransform(input);
          Matrix4 xtrans = Matrix4.createMatrixFromString(val);
          
          shape.setTransform(xtrans);
          
          // Update material transform inverse
          Material mat = shape.getMaterial();
          if (mat != null) {
            mat.setObjectTransform(xtrans.inverse());
          }
          
          Utilities.shapes.set(selected, shape);
          System.out.println("SHAPE WITH NEW TRANSFORM VALS: " + Utilities.shapes.get(selected));
          
          return;
        }
    });
    zpanel.add(changeTransformButton);
    
    JButton changeAnimSettingsButton = ModernComponentFactory.createPrimaryButton("Change Anim Transforms");
    changeAnimSettingsButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent evt) {
          final int usize = Utilities.shapes.size();
          if (usize < 1) return;
          String[] names = new String[usize];
          for (int i = 0; i < usize; i++) {
            names[i] = i + ": " + (Utilities.shapes.get(i).getNameInfo());
          }
          JList<String> list = new JList<String>(names);
          list.setForeground(Color.ORANGE.darker());
          list.setFont(new Font("Serif", 1, 20));
          list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
          JScrollPane scroll = new JScrollPane(list);
          int resultx = GuiUtil.showConfirmDialogAndRestoreFocus(renderPanel, scroll,
            "Select shape for change its animation values:",
          JOptionPane.OK_CANCEL_OPTION);
          if (resultx != JOptionPane.OK_OPTION) return;
          int selected = list.getSelectedIndex();
          if (selected < 0) {
            JOptionPane.showMessageDialog(renderPanel, "Select a shape please!");
            return;
          }
          
          EMShape shape = Utilities.shapes.get(selected);
          
          String ta = (shape.getAnimationTransforms()[0]).toBracketString();
          String tb = (shape.getAnimationTransforms()[1]).toBracketString();
          String tall = (ta + ":" + tb);
          
          Object oinput = GuiUtil.showInputDialogAndRestoreFocus(
            renderPanel,
            Utilities.VAL_SHAPE_STR,
            Utilities.USER_INPUT,
            JOptionPane.QUESTION_MESSAGE,
            null,
            null,
            tall
          );
          
          String input = "";
          if (oinput != null) {
            input = oinput.toString();
            } else {
            input = null;
          }
          
          if (input == null) return;
          if (input.length() < 25) return;
          if (input.indexOf(":") < 0) return;
          
          String[] vals = Utilities.parseXYZTransform(input);
          if (vals == null) return;
          if (vals.length < 2) return;
          
          Matrix4 a1m = Matrix4.createMatrixFromString(vals[0]);
          Matrix4 a2m = Matrix4.createMatrixFromString(vals[1]);
          shape.setAnimationTransforms(new Matrix4[]{a1m, a2m});
          
          Utilities.shapes.set(selected, shape);
          System.out.println("SHAPE WITH NEW ANIM VALS: " + Utilities.shapes.get(selected));
          return;
        }
    });
    zpanel.add(changeAnimSettingsButton);
    
    JButton clearSelectedShapesBtn = ModernComponentFactory.createPrimaryButton("Clear Selected Shapes");
    clearSelectedShapesBtn.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent e) {
          if (Utilities.shapes.isEmpty()) return;
          
          StringBuffer sb = new StringBuffer();
          
          final int ssize = Utilities.shapes.size();
          
          for (int i = 0; i < ssize; i++) {
            sb.append("" + i + ": " + (Utilities.shapes.get(i).getNameInfo()) + "\n");
          }
          sb.append("\nPlease enter shape numbers separated with comma\nfor remove after ###:\n");
          shapesListArea.setText (sb.toString());
          
          int result = GuiUtil.showConfirmDialogAndRestoreFocus(renderPanel,
            new JScrollPane(shapesListArea),
            "Shapes List:",
          JOptionPane.OK_CANCEL_OPTION);
          if (result != JOptionPane.OK_OPTION) return;
          
          String res = shapesListArea.getText();
          int index = res.lastIndexOf("###:");
          if (index < 0) return;
          
          res = (res.substring(index+4)).replaceAll("\n", "").trim();
          if (res.length() < 1) return;
          
          String[] strs = res.split(",");
          int rslen = strs.length;
          
          int[] rs = new int[rslen];
          for (int i = 0; i < rslen; i++) {
            try {
              rs[i] = Integer.parseInt(strs[i]);
              } catch (NumberFormatException nfe) {
              System.out.println("ERROR: " + nfe.getMessage());
              continue;
            }
          }
          
          java.util.Arrays.sort(rs);
          for (int i = rslen-1; i >= 0; i--) {
            System.out.println("Removing: " + rs [i]);
            Utilities.shapes.remove(rs[i]);
          }
          
          return;
        }
    });
    zpanel.add(clearSelectedShapesBtn);
    
    JButton clearLastShapeBtn = ModernComponentFactory.createPrimaryButton("Clear Last Shape");
    clearLastShapeBtn.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent e) {
          if (Utilities.shapes.isEmpty()) return;
          Utilities.shapes.remove(Utilities.shapes.size() - 1);
        }
    });
    zpanel.add(clearLastShapeBtn);
    
    panel.add(zpanel, BorderLayout.SOUTH);
    
    return panel;
  }
  
  private void addShape() {
    String shapeType = (String) shapeCombo.getSelectedItem();
    
    // CSG operations
    if (shapeType.equals("UnionCSG") ||
      shapeType.equals("IntersectionCSG") ||
      shapeType.equals("DifferenceCSG")) {
      if (Utilities.shapes.size() < 2) {
        JOptionPane.showMessageDialog(this, "At least 2 shapes required for CSG.");
        return;
      }
      
      String shapeTemplate = Utilities.getShapeTemplate(shapeType);
      shapeParamArea.setText(shapeTemplate);
      int result = GuiUtil.showConfirmDialogAndRestoreFocus(this,
        new JScrollPane(shapeParamArea),
        "Edit " + shapeType + " Parameters",
      JOptionPane.OK_CANCEL_OPTION);
      if (result != JOptionPane.OK_OPTION) return;
      String text = shapeParamArea.getText();
      Matrix4 animTransform1 = Utilities.parseAnimationTransform(text, "firstAnim_transform");
      Matrix4 animTransform2 = Utilities.parseAnimationTransform(text, "secondAnim_transform");
      int shdw = Utilities.parseColor(text, "shadowColor");
      double bias = Utilities.parseDouble(text, "shadowBias");
      
      final int usize = Utilities.shapes.size();
      String[] names = new String[usize];
      for (int i = 0; i < usize; i++) {
        names[i] = i + ": " + (Utilities.shapes.get(i).getNameInfo());
      }
      JList<String> list = new JList<String>(names);
      list.setForeground(Color.ORANGE.darker());
      list.setFont(new Font("Serif", 1, 20));
      list.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
      JScrollPane scroll = new JScrollPane(list);
      int resultx = GuiUtil.showConfirmDialogAndRestoreFocus(this, scroll,
        "Select shapes for " + shapeType + " (min 2):",
      JOptionPane.OK_CANCEL_OPTION);
      if (resultx != JOptionPane.OK_OPTION) return;
      int[] selected = list.getSelectedIndices();
      if (selected.length < 2) {
        JOptionPane.showMessageDialog(this, "Select at least 2 shapes.");
        return;
      }
      if (shapeType.equals("DifferenceCSG") && selected.length != 2) {
        JOptionPane.showMessageDialog(this, "DifferenceCSG requires exactly 2 shapes.");
        return;
      }
      
      EMShape[] selectedShapes = new EMShape[selected.length];
      for (int i = 0; i < selected.length; i++) {
        selectedShapes[i] = Utilities.shapes.get(selected[i]);
      }
      
      EMShape csg = null;
      
      if (shapeType.equals("UnionCSG")) {
        csg = new UnionCSG(selectedShapes[0], selectedShapes[1]);
        for (int i = 2; i < selected.length; i++) {
          csg = new UnionCSG(csg, selectedShapes[i]);
        }
        } else if (shapeType.equals("IntersectionCSG")) {
        csg = new IntersectionCSG(selectedShapes[0], selectedShapes[1]);
        for (int i = 2; i < selected.length; i++) {
          csg = new IntersectionCSG(csg, selectedShapes[i]);
        }
        } else if (shapeType.equals("DifferenceCSG")) {
        csg = new DifferenceCSG(selectedShapes[0], selectedShapes[1]);
      }
      
      // Apply transform
      Matrix4 T = buildTransform();
      csg.setTransform(T);
      csg.setAnimationTransforms(new Matrix4[]{animTransform1, animTransform2});
      csg.setShadowColor(shdw);
      csg.setShadowBias(bias);
      
      // Select material
      String matType = (String) materialCombo.getSelectedItem();
      String matTemplate = Utilities.getMaterialTemplate(matType);
      materialParamArea.setText(matTemplate);
      result = GuiUtil.showConfirmDialogAndRestoreFocus(this,
        new JScrollPane(materialParamArea),
        "Edit Material for CSG",
      JOptionPane.OK_CANCEL_OPTION);
      Material mat = new AmberMaterial();
      if (result == JOptionPane.OK_OPTION) {
        mat = Utilities.createMaterialFromText(matType, materialParamArea.getText());
        if (mat != null) {
          mat.setObjectTransform(T.inverse());
          csg.setMaterial(mat);
          } else {
          System.out.println("Null Material, using AmberMaterial...");
          mat = new AmberMaterial();
          mat.setObjectTransform(T.inverse());
          csg.setMaterial(mat);
        }
        } else {
        System.out.println("Null Material, using AmberMaterial...");
        mat.setObjectTransform(T.inverse());
        csg.setMaterial(mat);
      }
      
      // Remove old shapes, add CSG
      for (int i = (selected.length - 1); i >= 0; i--) {
        Utilities.shapes.remove(selected[i]);
      }
      Utilities.shapes.add(csg);
      
      return;
    }
    
    // Normal shapes
    String shapeTemplate = Utilities.getShapeTemplate(shapeType);
    shapeParamArea.setText(shapeTemplate);
    int result = GuiUtil.showConfirmDialogAndRestoreFocus(this,
      new JScrollPane(shapeParamArea),
      "Edit " + shapeType + " Parameters",
    JOptionPane.OK_CANCEL_OPTION);
    if (result != JOptionPane.OK_OPTION) return;
    
    EMShape shape = Utilities.createShapeFromText(shapeType, shapeParamArea.getText());
    if (shape == null) return;
    
    Matrix4 T = buildTransform();
    shape.setTransform(T);
    
    //String matType = (String) materialCombo.getSelectedItem();
    //String matTemplate = Utilities.getMaterialTemplate(matType);
    
    String matType = (String) materialCombo.getSelectedItem();
    String matTemplate = "";
    
    if (matType.equals(lastSelectedMaterialType)) {
      if (lastSelectedMaterialParams.length() > 10) {
        matTemplate = Utilities.extractMaterialProperties(lastSelectedMaterialParams);
        } else {
        matTemplate = Utilities.getMaterialTemplate(matType);
      }
    }
    else {
      matTemplate = Utilities.getMaterialTemplate(matType);
    }
    
    materialParamArea.setText(matTemplate);
    
    result = GuiUtil.showConfirmDialogAndRestoreFocus(this,
      new JScrollPane(materialParamArea),
      "Edit " + matType + " Parameters",
    JOptionPane.OK_CANCEL_OPTION);
    
    Material mat = new AmberMaterial();
    if (result == JOptionPane.OK_OPTION) {
      mat = Utilities.createMaterialFromText(matType, materialParamArea.getText());
      if (mat != null) {
        mat.setObjectTransform(T.inverse());
        shape.setMaterial(mat);
        } else {
        System.out.println("Null material, using amber instead...");
        mat = new AmberMaterial();
        mat.setObjectTransform(T.inverse());
        shape.setMaterial(mat);
      }
      } else {
      System.out.println("Cancelled material, using amber instead...");
      mat = new AmberMaterial();
      mat.setObjectTransform(T.inverse());
      shape.setMaterial(mat);
    }
    
    Utilities.shapes.add(shape);
    
    lastSelectedMaterialType = matType;
    lastSelectedMaterialParams = mat.toString();
    
    return;
  }
  
  private void renderAnimScene() throws Exception {
    final int totalFrames = Integer.parseInt(countField.getText());
    if (Utilities.shapes.isEmpty()) return;
    
    String campos = camSumSubField.getText();
    String[] splitz = campos.split(":");
    String[] delta1 = splitz[0].split(",");
    String[] delta2 = splitz[1].split(",");
    
    Point3 camDelta1 = new Point3(Utilities.parseDouble(delta1[0]), Utilities.parseDouble(delta1[1]), Utilities.parseDouble(delta1[2]));
    Point3 camDelta2 = new Point3(Utilities.parseDouble(delta2[0]), Utilities.parseDouble(delta2[1]), Utilities.parseDouble(delta2[2]));
    Point3 originalCamPos = camera.getCameraPosition();
    
    // Save original values for final reset
    List<Matrix4> originalTransforms = new ArrayList<Matrix4>();
    List<Matrix4[]> originalAnimTransforms = new ArrayList<Matrix4[]>();
    List<Double> originalIntensities = new ArrayList<Double>();
    List<AnimationInfo> originalAnimInfos = new ArrayList<AnimationInfo>();
    
    // NEW: Save original light positions and colors for animation
    List<Point3> originalLightPositions = new ArrayList<Point3>();
    List<Integer> originalLightColors = new ArrayList<Integer>();
    
    // Temp Point3 for re-use
    Point3 tempPos = new Point3();
    
    for (EMShape shape : Utilities.shapes) {
      originalTransforms.add(shape.getTransform());
      originalAnimTransforms.add(shape.getAnimationTransforms());
      originalAnimInfos.add(new AnimationInfo(
          shape.isVisible(),
          shape.isShadowEnable(),
          shape.isShadowOnly(),
          shape.isReflective(),
      shape.isRefractive()));
    }
    for (Light light : Utilities.lights) {
      originalIntensities.add(light.getIntensity());
      if (light.getPosition() != null) {
        tempPos.set(light.getPosition());
        originalLightPositions.add(new Point3(tempPos.x, tempPos.y, tempPos.z));
        } else {
        originalLightPositions.add(null);
      }
      originalLightColors.add(light.getColor());
    }
    
    // Store end values of first half for second half
    List<Matrix4> firstHalfEndTransforms = new ArrayList<Matrix4>();
    List<Double> firstHalfEndIntensities = new ArrayList<Double>();
    List<Point3> firstHalfEndPositions = new ArrayList<Point3>();
    List<Integer> firstHalfEndColors = new ArrayList<Integer>();
    
    // Animation directory
    File animDir = new File("animImages/scene_" + Utilities.createDateString() + "_" + (String.format("%03d", ++CURSCN)));
    while(animDir.exists()) animDir = new File("animImages/scene_" + Utilities.createDateString() + "_" + (String.format("%03d", ++CURSCN)));
    animDir.mkdir();
    new File("guiScenes/" + animDir.getName()).mkdir();
    
    for (EMShape shape : Utilities.shapes) {
      firstHalfEndTransforms.add(shape.getTransform());
    }
    for (Light light : Utilities.lights) {
      firstHalfEndIntensities.add(light.getIntensity());
      if (light.getPosition() != null) {
        tempPos.set(light.getPosition());
        firstHalfEndPositions.add(new Point3(tempPos.x, tempPos.y, tempPos.z));
        } else {
        firstHalfEndPositions.add(null);
      }
      firstHalfEndColors.add(light.getColor());
    }
    
    // ALL FRAMES - One loop
    for (int frame = 0; frame < totalFrames; frame++) {
      if (isCancelledAnimation) break;
      
      boolean isFirstHalf = frame < (totalFrames / 2);
      int animIndex = isFirstHalf ? 0 : 1;
      
      int relativeFrame;
      if (isFirstHalf) {
        relativeFrame = frame;
        } else {
        relativeFrame = frame - (totalFrames / 2);
      }
      
      // SAME transformFrame logic as shapes!
      int transformFrame = relativeFrame + 1;
      
      // CAMERA MOVEMENT
      Point3 currentCamPos;
 
 //     if (isFirstHalf) {
  //      currentCamPos = originalCamPos.add(camDelta1.multiply(relativeFrame));
  //      } else {
  //      currentCamPos = originalCamPos.add(camDelta1.multiply(totalFrames/2))
  //      .add(camDelta2.multiply(relativeFrame));
  //    }
  
	  int halfFrames = totalFrames / 2;

	  if (isFirstHalf) {
			// new Point3 for avoiding mutable/inmutable problems
			double newX = originalCamPos.x + (camDelta1.x * (relativeFrame + 1));
			double newY = originalCamPos.y + (camDelta1.y * (relativeFrame + 1));
			double newZ = originalCamPos.z + (camDelta1.z * (relativeFrame + 1));
			currentCamPos = new Point3(newX, newY, newZ);
	  } else {
			Point3 firstHalfEndPos = new Point3(
				originalCamPos.x + (camDelta1.x * halfFrames),
				originalCamPos.y + (camDelta1.y * halfFrames),
				originalCamPos.z + (camDelta1.z * halfFrames)
			);
			double newX = firstHalfEndPos.x + (camDelta2.x * (relativeFrame + 1));
			double newY = firstHalfEndPos.y + (camDelta2.y * (relativeFrame + 1));
			double newZ = firstHalfEndPos.z + (camDelta2.z * (relativeFrame + 1));
			currentCamPos = new Point3(newX, newY, newZ);
	  }
  
      camera.setCameraPosition(currentCamPos);
      
      AnimationInfo ainfo = null;
      
      // UPDATE SHAPE TRANSFORMS
      for (int i = 0; i < Utilities.shapes.size(); i++) {
        EMShape shape = Utilities.shapes.get(i);
        Matrix4 animT = originalAnimTransforms.get(i)[animIndex];
        
        Matrix4 scaledAnimT = new Matrix4();
        scaledAnimT.setTx(animT.getTx() * transformFrame);
        scaledAnimT.setTy(animT.getTy() * transformFrame);
        scaledAnimT.setTz(animT.getTz() * transformFrame);
        scaledAnimT.setRx(animT.getRx() * transformFrame);
        scaledAnimT.setRy(animT.getRy() * transformFrame);
        scaledAnimT.setRz(animT.getRz() * transformFrame);
        scaledAnimT.setSx(((animT.getSx()-1) * transformFrame) + 1);
        scaledAnimT.setSy(((animT.getSy()-1) * transformFrame) + 1);
        scaledAnimT.setSz(((animT.getSz()-1) * transformFrame) + 1);
        
        Matrix4 baseTransform;
        if (isFirstHalf) {
          baseTransform = originalTransforms.get(i);
          } else {
          if (i < firstHalfEndTransforms.size()) {
            baseTransform = firstHalfEndTransforms.get(i);
            } else {
            baseTransform = originalTransforms.get(i);
          }
        }
        
        Matrix4 newTransform = Matrix4.add(baseTransform, scaledAnimT);
        shape.setTransform(newTransform);
        
        if (isFirstHalf && frame == (totalFrames / 2) - 1) {
          if (i < firstHalfEndTransforms.size()) {
            firstHalfEndTransforms.set(i, newTransform);
          }
        }
        
        String oinfo = shape.getOtherAnimationInfo();
        String[] oinfos = oinfo.split(",");
        final int clen = oinfos.length;
        
        if (oinfos != null && clen > 0 && frame < clen) {
          ainfo = createAnimationInfo(oinfos[frame].trim().replaceAll(" ", ""));
          } else if (originalAnimInfos != null && i < originalAnimInfos.size()) {
          ainfo = originalAnimInfos.get(i);
          } else {
          ainfo = new AnimationInfo(
            shape.isVisible(),
            shape.isShadowEnable(),
            shape.isShadowOnly(),
            shape.isReflective(),
            shape.isRefractive()
          );
        }
        
        shape.setVisible(ainfo.isVisible());
        shape.setShadowEnable(ainfo.isShadowEnable());
        shape.setShadowOnly(ainfo.isShadowOnly());
        shape.setReflective(ainfo.isReflective());
        shape.setRefractive(ainfo.isRefractive());
        
        Material mat = shape.getMaterial();
        if (mat != null) {
          mat.setObjectTransform(newTransform.inverse());
        }
      }
      
      // ============================================================
      // LIGHT UPDATES - Intensity, Position, Color
      // ============================================================
      for (int i = 0; i < Utilities.lights.size(); i++) {
        Light light = Utilities.lights.get(i);
        
        // ----- INTENSITY ANIMATION (EXISTING) -----
        double[] incDec = light.getIncDecIntensity();
        double baseIntensity = originalIntensities.get(i);
        
        if (isFirstHalf) {
          double newIntensity = baseIntensity + (incDec[0] * relativeFrame);
          light.setIntensity(newIntensity);
          
          if (frame == (totalFrames / 2) - 1) {
            if (i < firstHalfEndIntensities.size()) {
              firstHalfEndIntensities.set(i, newIntensity);
            }
          }
          } else {
          double firstHalfMax = baseIntensity + (incDec[0] * (totalFrames / 2));
          double newIntensity = firstHalfMax + (incDec[1] * relativeFrame);
          light.setIntensity(newIntensity);
        }
        
        // ----- POSITION ANIMATION (NEW) - uses transformFrame! -----
        double[] posDelta = light.getPositionDelta();
        Point3 originalPos = originalLightPositions.get(i);
        
        if (originalPos != null && posDelta != null && posDelta.length >= 3) {
          Point3 newPos = new Point3();
          if (isFirstHalf) {
            double newX = originalPos.x + (posDelta[0] * transformFrame);
            double newY = originalPos.y + (posDelta[1] * transformFrame);
            double newZ = originalPos.z + (posDelta[2] * transformFrame);
            newPos.set(newX, newY, newZ);
            
            if (frame == (totalFrames / 2) - 1) {
              if (i < firstHalfEndPositions.size()) {
                firstHalfEndPositions.get(i).set(newPos);
              }
            }
            } else {
            Point3 firstHalfEnd = firstHalfEndPositions.get(i);
            if (firstHalfEnd != null) {
              double newX = firstHalfEnd.x + (posDelta[0] * transformFrame);
              double newY = firstHalfEnd.y + (posDelta[1] * transformFrame);
              double newZ = firstHalfEnd.z + (posDelta[2] * transformFrame);
              newPos.set(newX, newY, newZ);
              } else {
              newPos.set(originalPos);
            }
          }
          light.setPosition(newPos);
        }
        
        // ----- COLOR ANIMATION (NEW) - uses transformFrame! -----
        int[] colDelta = light.getColorDelta();
        int originalColor = originalLightColors.get(i);
        
        if (colDelta != null && colDelta.length >= 4) {
          int newColor;
          if (isFirstHalf) {
            int a = ColorUtil.clampColor(((originalColor >> 24) & 0xFF) + (colDelta[0] * transformFrame));
            int r = ColorUtil.clampColor(((originalColor >> 16) & 0xFF) + (colDelta[1] * transformFrame));
            int g = ColorUtil.clampColor(((originalColor >> 8) & 0xFF) + (colDelta[2] * transformFrame));
            int b = ColorUtil.clampColor((originalColor & 0xFF) + (colDelta[3] * transformFrame));
            newColor = (a << 24) | (r << 16) | (g << 8) | b;
            
            if (frame == (totalFrames / 2) - 1) {
              if (i < firstHalfEndColors.size()) {
                firstHalfEndColors.set(i, newColor);
              }
            }
            } else {
            int firstHalfEndColor = firstHalfEndColors.get(i);
            int a = ColorUtil.clampColor(((firstHalfEndColor >> 24) & 0xFF) + (colDelta[0] * transformFrame));
            int r = ColorUtil.clampColor(((firstHalfEndColor >> 16) & 0xFF) + (colDelta[1] * transformFrame));
            int g = ColorUtil.clampColor(((firstHalfEndColor >> 8) & 0xFF) + (colDelta[2] * transformFrame));
            int b = ColorUtil.clampColor((firstHalfEndColor & 0xFF) + (colDelta[3] * transformFrame));
            newColor = (a << 24) | (r << 16) | (g << 8) | b;
          }
          light.setColor(newColor);
        }
      }
      
      // RENDER
      Scene scene = new Scene();
      for (EMShape s : Utilities.shapes) scene.addShape(s);
      for (Light l : Utilities.lights) scene.addLight(l);
      
      MuratRayTracer tracer = new MuratRayTracer(scene, width, height, bgColor);
      tracer.setCamera(camera);
      
      renderImage = tracer.render();
      renderPanel.setBufferedImage(renderImage);
      renderPanel.repaint();
      
      // SAVE
      File file = new File(animDir.getPath() + "/animScene_" + String.format("%03d", frame) + ".png");
      ImageIO.write(renderImage, "PNG", file);
      saveSceneFile(file, Utilities.shapes, Utilities.lights, animDir.getName());
      
      System.out.println("Frame " + (frame + 1) + "/" + (totalFrames) + " saved");
      try { Thread.sleep(100); } catch (InterruptedException ex) { }
    }
    
    // RESTORE ORIGINAL VALUES
    camera.setCameraPosition(originalCamPos);
    
    AnimationInfo ainfo = null;
    for (int i = 0; i < Utilities.shapes.size(); i++) {
      Utilities.shapes.get(i).setTransform(originalTransforms.get(i));
      Utilities.shapes.get(i).setAnimationTransforms(originalAnimTransforms.get(i));
      ainfo = originalAnimInfos.get(i);
      Utilities.shapes.get(i).setVisible(ainfo.isVisible());
      Utilities.shapes.get(i).setShadowEnable(ainfo.isShadowEnable());
      Utilities.shapes.get(i).setShadowOnly(ainfo.isShadowOnly());
      Utilities.shapes.get(i).setReflective(ainfo.isReflective());
      Utilities.shapes.get(i).setRefractive(ainfo.isRefractive());
    }
    for (int i = 0; i < Utilities.lights.size(); i++) {
      Light light = Utilities.lights.get(i);
      light.setIntensity(originalIntensities.get(i));
      Point3 origPos = originalLightPositions.get(i);
      if (origPos != null) {
        light.setPosition(origPos);
      }
      light.setColor(originalLightColors.get(i));
    }
    
    if (!isCancelledAnimation) {
    JOptionPane.showMessageDialog(renderPanel,
      "<html><body><font color='blue' size='5'>Animation completed! " + 
      (totalFrames) + " frames</font></body></html>");
    } else {
		JOptionPane.showMessageDialog(renderPanel,
      "<html><body><font color='red' size='5'>Animation cancelled!</font></body></html>");
	}
  }
  
  private AnimationInfo createAnimationInfo(String mtext) {
    AnimationInfo ainfo = new AnimationInfo(true, true, false, true, true);
    if (mtext.length() < 5) return ainfo;
    
    String text = mtext.toLowerCase();
    
    boolean isVisibleShape = true;
    boolean isShadowEnableShape = true;
    boolean isShadowOnlyShape = false;
    boolean isReflectiveShape = true;
    boolean isRefractiveShape = true;
    
    char chr = text.charAt(0);
    if (chr != 'v') isVisibleShape = false;
    chr = text.charAt(1);
    if (chr != 'e') isShadowEnableShape = false;
    chr = text.charAt(2);
    if (chr == 'o') isShadowOnlyShape = true;
    chr = text.charAt(3);
    if (chr != 'f') isReflectiveShape = false;
    chr = text.charAt(4);
    if (chr != 'r') isRefractiveShape = false;
    
    ainfo = new AnimationInfo(isVisibleShape, isShadowEnableShape,
      isShadowOnlyShape, isReflectiveShape,
    isRefractiveShape);
    
    return ainfo;
  }
  
  private void renderScene() {
    try {
      Scene scene = new Scene();
      for (EMShape s : Utilities.shapes) {
        scene.addShape(s);
        System.out.println(s);
        if (s.getMaterial() != null) {
          System.out.println("MATERIAL/TEXTURE:" + Utilities.getShortName(s.getMaterial().toString()));
        }
      }
      for (Light l : Utilities.lights) {
        scene.addLight(l);
        System.out.println(Utilities.getShortName(l.toString()));
      }
      for (TextAddInfo tai : Utilities.textInfos) {
        scene.addTextAddInfo(tai);
        System.out.println(Utilities.getShortName(tai.toString()));
      }
      
      bgColor = Utilities.parseColor(bgColorField.getText());
      
      MuratRayTracer tracer = new MuratRayTracer(scene, width, height, bgColor);
      if (camera != null) tracer.setCamera(camera);
      
      double startMS = (double)(System.currentTimeMillis());
      
      currentTracer = tracer;
      renderImage = tracer.render();
      
      renderPanel.setBufferedImage(renderImage);
      renderPanel.repaint();
      
      double endMS = (double)(System.currentTimeMillis());
      double ptime = (endMS - startMS) / MILD;
      System.out.println("\nRender time: " + ptime + " sn.\n");
      } catch (Exception ex) {
      ex.printStackTrace();
      JOptionPane.showMessageDialog(this, "Render failed: " + ex.getMessage());
    }
    
    SwingUtilities.invokeLater(new Runnable() {
        @Override
        public void run() {
          Component lastFocused = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
          if (lastFocused != null) {
            lastFocused.requestFocus();
            } else {
            txField.requestFocus();
          }
        }
    });
  }
  
  private void saveScene() {
    if (renderImage == null) return;
    
    int rep = imageChooser.showSaveDialog(renderPanel);
    if (rep != JFileChooser.APPROVE_OPTION) return;
    
    File f = imageChooser.getSelectedFile();
    
    String format = getFormat(f);
    
    boolean errored = false;
    
    try {
      ImageIO.write(renderImage, format, f);
      System.out.println("Saved: " + f.getName());
      JOptionPane.showMessageDialog(renderPanel, "<html><body>Saved: <font size=\"5\">"+f.getName()+"</font></body></html>");
      } catch (IOException ioe) {
      ioe.printStackTrace();
      errored = true;
    }
    
    if (errored) return;
    
    try {
      saveSceneFileX(f);
      } catch (IOException ioe) {
      ioe.printStackTrace();
    }
    
    return;
  }
  
  private final String getFormat(File f) {
    String name = (f.getName()).toLowerCase(java.util.Locale.ENGLISH);
    
    String FMT = "PNG";
    if (name.endsWith(".png")) {
      FMT = "PNG";
      } else if (name.endsWith(".jpg")) {
      FMT = "JPG";
      } else if (name.endsWith(".jpeg")) {
      FMT = "JPEG";
      } else {
      FMT = "PNG";
    }
    
    return FMT;
  }
  
  private final void saveSceneFile(File fx) throws IOException {
    String name = fx.getName();
    int index = name.lastIndexOf(".");
    if (index < 0) return;
    name = name.substring(0, index);
    
    name = "guiScenes/" + name + ".txt";
    
    File f = new File(name);
    
    OutputStream fos = new FileOutputStream(f);
    PrintStream ps = new PrintStream(fos, true, "UTF-8");
    
    ps.println("# ===================================================");
    ps.println("# " + f.getName());
    ps.println("# ===================================================\n");
    
    ps.println("# Camera Settings");
    ps.println(camera.toString());
    
    ps.println("# Renderer Settings");
    ps.println(currentTracer.toString());
    
    ps.println("# Lighting");
    
    final int lsize = Utilities.lights.size();
    for (int i = 0; i < lsize; i++) {
      ps.println(Utilities.lights.get(i).toString());
      ps.println("");
    }
    
    ps.println("# Geometries/Shapes");
    
    final int ssize = Utilities.shapes.size();
    for (int i = 0; i < ssize; i++) {
      ps.println(Utilities.shapes.get(i).toString());
      if (i != ssize-1) ps.println("");
    }
    
    ps.println("\n# TextAddInfos");
    
    final int tinfoSize = Utilities.textInfos.size();
    for (int i = 0; i < tinfoSize; i++) {
      ps.println(Utilities.textInfos.get(i).toString());
      if (i != tinfoSize-1) ps.println("");
    }
    
    ps.println("\n-END-");
    
    ps.flush();
    ps.close();
    fos.flush();
    fos.close();
    
    System.out.println("Saved: " + name);
    
    return;
  }
  
  private final void saveSceneFileX(File fx) throws IOException {
    String name = fx.getName();
    int index = name.lastIndexOf(".");
    if (index < 0) return;
    name = name.substring(0, index);
    name = "scenes/" + name + ".txt";
    File f = new File(name);
    
    OutputStream fos = new FileOutputStream(f);
    PrintStream ps = new PrintStream(fos, true, "UTF-8");
    
    ps.println("# ===================================================");
    ps.println("# " + f.getName());
    ps.println("# ===================================================\n");
    
    ps.println("# Camera Settings");
    ps.println(camera.toString());
    
    ps.println("# Renderer Settings");
    ps.println(currentTracer.toString());
    
    ps.println("# Lighting");
    
    final int lsize = Utilities.lights.size();
    for (int i = 0; i < lsize; i++) {
      ps.println(Utilities.lights.get(i).toString());
      ps.println("");
    }
    
    ps.println("# Geometries/Shapes");
    
    final int ssize = Utilities.shapes.size();
    for (int i = 0; i < ssize; i++) {
      ps.println(Utilities.shapes.get(i).toString());
      if (i != ssize-1) ps.println("");
    }
    
    ps.println("\n# TextAddInfos");
    
    final int tinfoSize = Utilities.textInfos.size();
    for (int i = 0; i < tinfoSize; i++) {
      ps.println(Utilities.textInfos.get(i).toString());
      if (i != tinfoSize-1) ps.println("");
    }
    
    ps.println("\n-END-");
    
    ps.flush();
    ps.close();
    fos.flush();
    fos.close();
    
    System.out.println("Saved: " + name);
    
    // ============================================================
    // MESH OBJ FILE
    // ============================================================
    String meshName = fx.getName();
    int meshIndex = meshName.lastIndexOf(".");
    if (meshIndex < 0) return;
    meshName = meshName.substring(0, meshIndex);
    
    File meshFile = new File("mesh/" + meshName + ".obj");
    
    OutputStream meshFos = new FileOutputStream(meshFile);
    PrintStream meshPs = new PrintStream(meshFos, true, "UTF-8");
    
    meshPs.println("# Murat Ray Tracer Mesh Export");
    meshPs.println("# Generated from: " + fx.getName());
    meshPs.println("# Date: " + new java.util.Date());
    meshPs.println();
    
    int vertexOffset = 0;
    for (int i = 0; i < ssize; i++) {
      EMShape shape = Utilities.shapes.get(i);
      if (shape == null) continue;
      
      String meshData = shape.toObjString();
      if (meshData == null || meshData.isEmpty()) continue;
      
      // Parse vertices and faces from meshData
      // Extract material and transform info
      meshPs.println("# Shape: " + shape.getName() + " (" + shape.getClass().getSimpleName() + ")");
      
      // Write mesh data directly (toObjString already contains full OBJ format)
      meshPs.println(meshData);
      meshPs.println();
    }
    
    meshPs.flush();
    meshPs.close();
    meshFos.flush();
    meshFos.close();
    
    System.out.println("Mesh saved: mesh/" + meshFile.getName());
    
    return;
  }
  
  private final void saveSceneFile(File fx,
    java.util.List<EMShape> scShapes,
    java.util.List<Light> scLights,
    String sceneDirName) throws IOException {
    String name = fx.getName();
    int index = name.lastIndexOf(".");
    if (index < 0) return;
    name = name.substring(0, index);
    
    name = "guiScenes/" + sceneDirName + "/" + name + ".txt";
    
    File f = new File(name);
    
    OutputStream fos = new FileOutputStream(f);
    PrintStream ps = new PrintStream(fos, true, "UTF-8");
    
    ps.println("# ===================================================");
    ps.println("# " + f.getName());
    ps.println("# ===================================================\n");
    
    ps.println("# Camera Settings");
    ps.println(camera.toString());
    
    ps.println("# Renderer Settings");
    ps.println(currentTracer.toString());
    
    ps.println("# Lighting");
    
    final int lsize = scLights.size();
    for (int i = 0; i < lsize; i++) {
      ps.println(scLights.get(i).toString());
      ps.println("");
    }
    
    ps.println("# Geometries/Shapes");
    
    final int ssize = scShapes.size();
    for (int i = 0; i < ssize; i++) {
      ps.println(scShapes.get(i).toString());
      if (i != ssize-1) ps.println("");
    }
    
    ps.println("\n# TextAddInfos");
    
    final int tinfoSize = Utilities.textInfos.size();
    for (int i = 0; i < tinfoSize; i++) {
      ps.println(Utilities.textInfos.get(i).toString());
      if (i != tinfoSize-1) ps.println("");
    }
    
    ps.println("\n-END-");
    
    ps.flush();
    ps.close();
    fos.flush();
    fos.close();
    
    System.out.println("Saved: " + f.getName());
    return;
  }
  
  private final String toTransformString() {
    StringBuffer sb = new StringBuffer();
    sb.append("translate(");
    sb.append(txField.getText());
    sb.append(", ");
    sb.append(tyField.getText());
    sb.append(", ");
    sb.append(tzField.getText());
    sb.append(") * rotate(");
    sb.append(rxField.getText());
    sb.append(", ");
    sb.append(ryField.getText());
    sb.append(", ");
    sb.append(rzField.getText());
    sb.append(") * scale(");
    sb.append(sxField.getText());
    sb.append(", ");
    sb.append(syField.getText());
    sb.append(", ");
    sb.append(szField.getText());
    sb.append(");");
    
    return sb.toString();
  }
  
  private final class RenderPanel extends JPanel implements MouseListener {
    private BufferedImage bmg = null;
    
    private RenderPanel() {
      super(true);
      addMouseListener(this);
    }
    
    private BufferedImage getBufferedImage() {
      return bmg;
    }
    
    private void setBufferedImage(BufferedImage b) {
      this.bmg = b;
      if (b != null) {
        setPreferredSize(new Dimension(b.getWidth(), b.getHeight()));
        revalidate();
      }
      repaint();
    }
    
    protected void paintComponent(Graphics g) {
      super.paintComponent(g);
      
      if (this.bmg != null) {
        g.drawImage(this.bmg, 0, 0, this);
      }
      
      return;
    }
    
    @Override
    public void mouseClicked(MouseEvent e) {
      // Only handle double-clicks
      if (e.getClickCount() != 2) return;
      
      int x = e.getX();
      int y = e.getY();
      
      // Default values
      String argbHex = "0xFFFFFFFF";
      String rgbHex = "0xFFFFFF";
      String blendedWhiteHex = "0xFFFFFF";
      String blendedBlackHex = "0x000000";
      int alpha = 255;
      int red = 255;
      int green = 255;
      int blue = 255;
      
      // Check if click is within image bounds
      if (this.bmg != null &&
        x >= 0 && x < this.bmg.getWidth() &&
        y >= 0 && y < this.bmg.getHeight()) {
        
        // Get ARGB value from BufferedImage
        int argb = this.bmg.getRGB(x, y);
        
        // Extract ARGB components
        alpha = (argb >> 24) & 0xFF;
        red = (argb >> 16) & 0xFF;
        green = (argb >> 8) & 0xFF;
        blue = argb & 0xFF;
        
        // 1. Raw ARGB value (8 hex digits: AARRGGBB)
        argbHex = String.format("0x%02X%02X%02X%02X", alpha, red, green, blue);
        
        // 2. RGB without alpha (6 hex digits: RRGGBB)
        rgbHex = String.format("0x%02X%02X%02X", red, green, blue);
        
        // 3. Color as it appears on WHITE background
        float alphaRatio = alpha / 255.0f;
        float inverseAlpha = 1.0f - alphaRatio;
        
        int blendedRedWhite = (int)(red * alphaRatio + 255 * inverseAlpha);
        int blendedGreenWhite = (int)(green * alphaRatio + 255 * inverseAlpha);
        int blendedBlueWhite = (int)(blue * alphaRatio + 255 * inverseAlpha);
        blendedWhiteHex = String.format("0x%02X%02X%02X",
        blendedRedWhite, blendedGreenWhite, blendedBlueWhite);
        
        // 4. Color as it appears on BLACK background
        int blendedRedBlack = (int)(red * alphaRatio);
        int blendedGreenBlack = (int)(green * alphaRatio);
        int blendedBlueBlack = (int)(blue * alphaRatio);
        blendedBlackHex = String.format("0x%02X%02X%02X",
        blendedRedBlack, blendedGreenBlack, blendedBlueBlack);
      }
      
      // Calculate 3D world coordinates
      if (camera == null) camera = new Camera();
      Camera cam = camera.copy();
      Point3 p = Utilities.pixelToWorld(x, y, width, height, cam);
      String pstr = p.toString();
      
      // Calculate alpha percentage
      int alphaPercent = (int)((alpha / 255.0) * 100);
      
      // Create HTML message with all color information
      String message = String.format(
        "<html><body>" +
        "<b><font color=\"blue\" size=\"6\">%s</font></b><br/><br/>" +
        "<font size=\"5\"><b>2DX:</b> %d &nbsp;&nbsp; <b>2DY:</b> %d</font><br/><br/>" +
        "<font size=\"5\"><b>Raw ARGB:</b> <font color=\"%s\">&#9608;</font> %s</font><br/><br/>" +
        "<font size=\"5\"><b>RGB (no alpha):</b> <font color=\"%s\">&#9608;</font> %s</font><br/><br/>" +
        "<font size=\"5\"><b>On WHITE background:</b> <font color=\"%s\">&#9608;</font> %s</font><br/><br/>" +
        "<font size=\"5\"><b>On BLACK background:</b> <font color=\"%s\">&#9608;</font> %s</font><br/><br/>" +
        "<font size=\"5\"><b>Alpha: %d/255 (%d%% opaque)</b></font>" +
        "</body></html>",
        pstr,
        x, y,
        argbHex, argbHex,
        rgbHex, rgbHex,
        blendedWhiteHex, blendedWhiteHex,
        blendedBlackHex, blendedBlackHex,
        alpha, alphaPercent
      );
      
      // Show dialog with all information
      JOptionPane.showMessageDialog(renderPanel, message);
      
      return;
    }
    
    @Override
    public void mousePressed(MouseEvent e) {
    }
    
    @Override
    public void mouseReleased(MouseEvent e) {
    }
    
    @Override
    public void mouseEntered(MouseEvent e) {
    }
    
    @Override
    public void mouseExited(MouseEvent e) {
    }
  }
  
  // ——————— UTILS ———————
  private Matrix4 buildTransform() {
    double tx = Utilities.parseDouble(txField.getText());
    double ty = Utilities.parseDouble(tyField.getText());
    double tz = Utilities.parseDouble(tzField.getText());
    double rx = Utilities.parseDouble(rxField.getText());
    double ry = Utilities.parseDouble(ryField.getText());
    double rz = Utilities.parseDouble(rzField.getText());
    double sx = Utilities.parseDouble(sxField.getText());
    double sy = Utilities.parseDouble(syField.getText());
    double sz = Utilities.parseDouble(szField.getText());
    
    Matrix4 T = Matrix4.identity();
    T = T.multiply(Matrix4.translate(tx, ty, tz));
    T = T.multiply(Matrix4.rotateZ(rz));
    T = T.multiply(Matrix4.rotateY(ry));
    T = T.multiply(Matrix4.rotateX(rx));
    T = T.multiply(Matrix4.scale(sx, sy, sz));
    return T;
  }
  
  /**
  private Matrix4 buildTransform() {
  double tx = Utilities.parseDouble(txField.getText());
  double ty = Utilities.parseDouble(tyField.getText());
  double tz = Utilities.parseDouble(tzField.getText());
  double rx = Utilities.parseDouble(rxField.getText());
  double ry = Utilities.parseDouble(ryField.getText());
  double rz = Utilities.parseDouble(rzField.getText());
  double sx = Utilities.parseDouble(sxField.getText());
  double sy = Utilities.parseDouble(syField.getText());
  double sz = Utilities.parseDouble(szField.getText());
  
  Matrix4 T = Matrix4.identity();
  // Scale first
  T = T.multiply(Matrix4.scale(sx, sy, sz));
  T = T.multiply(Matrix4.rotateZ(rz));
  T = T.multiply(Matrix4.rotateY(ry));
  T = T.multiply(Matrix4.rotateX(rx));
  T = T.multiply(Matrix4.translate(tx, ty, tz));
  return T;
  }
   */
  
  private static final void setManagerColorsFonts() {
    Font bigFont = new Font("Arial", Font.PLAIN, 20);
    Color textColor = Color.BLUE;
    
    UIManager.put("TextField.font", bigFont);
    UIManager.put("Label.font", bigFont);
    UIManager.put("Button.font", bigFont);
    UIManager.put("OptionPane.messageFont", bigFont);
    
    UIManager.put("TextField.foreground", textColor);
    UIManager.put("Label.foreground", textColor);
    UIManager.put("OptionPane.messageForeground", textColor);
    UIManager.put("Button.foreground", textColor);
  }
  
  public static void main(String[] args) {
    setManagerColorsFonts();
    javax.swing.SwingUtilities.invokeLater(new Runnable() {
        public void run() {
          new MuratRayTracerGUI().setVisible(true);
        }
    });
  }
  
}
