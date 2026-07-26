// Murat Inan
package net.murat.gui;

// JAVA
import java.io.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;

// CUSTOM
import net.murat.light.*;
import net.murat.material.*;
import net.murat.shape.*;
import net.murat.math.*;
import net.murat.lovert.*;
import net.murat.util.*;

public class SceneParser {
  private final Map<String, EMShape> shapes = new LinkedHashMap<String, EMShape>();
  private final Map<String, Light> lights = new LinkedHashMap<String, Light>();
  private final java.util.List<EMShape> sceneShapes = new ArrayList<EMShape>();
  private final java.util.List<Light> sceneLights = new ArrayList<Light>();
  protected final java.util.List<TextAddInfo> tInfos = new ArrayList<TextAddInfo>();
  
  private Camera camera = new Camera();
  private int bgColor = 0xFF0000FF;
  private int width = 512;
  private int height = 512;
  
  private int shapeCounter = 0;
  
  private final int materlen = "Material".length();
  
  public SceneParser() {
    camera.setCameraPosition(new Point3(0, 0, 5));
    camera.setLookAt(new Point3(0, 0, 0));
    camera.setUpVector(new Vector3(0, 1, 0));
    camera.setFov(60.0);
    camera.setOrthographic(false);
    camera.setReflective(true);
    camera.setRefractive(true);
    camera.setShadowsEnabled(true);
    camera.setMaxRecursionDepth(3);
    camera.setSupersamplingGrid(1);
    camera.setAnimationPoints(new Point3[]{new Point3(0, 0, 0), new Point3(0, 0, 0)});
  }
  
  public BufferedImage renderScene(String filename) throws IOException {
    parseSceneFile(filename);
    return render();
  }
  
  public BufferedImage renderScene(File file) throws IOException {
    parseSceneFile(file);
    return render();
  }
  
  private void parseSceneFile(String filename) throws IOException {
    parseSceneFile(new File(filename));
  }
  
  private void parseSceneFile(File file) throws IOException {
    shapes.clear();
    lights.clear();
    sceneShapes.clear();
    sceneLights.clear();
    shapeCounter = 0;
    
    java.util.List<String> lines = readFileLines(file);
    parseSections(lines);
    buildScene();
  }
  
  private java.util.List<String> readFileLines(File file) throws IOException {
    java.util.List<String> lines = new ArrayList<String>();
    try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
      String line;
      while ((line = reader.readLine()) != null) {
        line = line.trim();
        if (!line.isEmpty() && !line.startsWith("//") && !line.startsWith("#")) {
          lines.add(line);
        }
      }
    }
    return lines;
  }
  
  //################
  public java.util.List<EMShape> loadMeshesFromObj(File file) throws IOException {
    System.out.println("=== LOADING OBJ FILE (multi-shape) ===");
    System.out.println("File: " + file.getAbsolutePath());
    
    StringBuilder content = new StringBuilder();
    try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
      String line;
      while ((line = reader.readLine()) != null) {
        content.append(line).append("\n");
      }
    }
    
    String objContent = content.toString();
    System.out.println("OBJ content length: " + objContent.length() + " characters");
    
    java.util.List<EMShape> shapes = parseMeshFromObj(objContent);
    
    if (shapes == null || shapes.isEmpty()) {
      System.err.println("No shapes parsed from OBJ file");
      return java.util.Collections.emptyList();
    }
    
    System.out.println("Parsed " + shapes.size() + " shape(s), returning all separately");
    return shapes;
  }
  
  public EMShape loadMeshFromObj(File file) throws IOException {
    java.util.List<EMShape> shapes = loadMeshesFromObj(file);
    
    if (shapes.isEmpty()) {
      return null;
    }
    
    if (shapes.size() > 1) {
      System.err.println("WARNING: OBJ file contains " + shapes.size()
        + " shapes, but loadMeshFromObj() only returns one. "
        + "Use loadMeshesFromObj(File) instead to load all shapes correctly. "
      + "Returning first shape only: " + shapes.get(0).getName());
    }
    
    EMShape shape = shapes.get(0);
    System.out.println("Returning single shape: " + shape.getName());
    return shape;
  }
  
  private java.util.List<EMShape> parseMeshFromObj(String objContent) {
    java.util.List<EMShape> result = new java.util.ArrayList<EMShape>();
    
    try {
      String[] blocks = objContent.split("# ===== END =====");
      
      for (String block : blocks) {
        if (block.trim().isEmpty()) continue;
        
        java.util.List<Point3> vertices = new java.util.ArrayList<Point3>();
        java.util.List<Triangle> triangles = new java.util.ArrayList<Triangle>();
        Matrix4 transform = Matrix4.identity();
        String name = "mesh";
        boolean isPlane = false;
        
        int shadowColor = 0xFF000000;
        double shadowBias = 0.001;
        boolean isVisible = true;
        boolean isShadowEnable = true;
        boolean isShadowOnly = false;
        boolean isReflective = true;
        boolean isRefractive = true;
        boolean isVisibleSpecial = true;
        String otherAnimationInfo = "veofr,0e0fr,veofr";
        Matrix4 firstAnim = Matrix4.identity();
        Matrix4 secondAnim = Matrix4.identity();
        
        // HER SHAPE ICIN AYRI MATERIAL
        Material material = null;
        
        String[] lines = block.split("\n");
        StringBuilder materialBlock = new StringBuilder();
        boolean inMaterial = false;
        int materialBraceCount = 0;
        
        for (String line : lines) {
          line = line.trim();
          if (line.isEmpty()) continue;
          
          if (line.startsWith("#")) {
            if (line.startsWith("# Shape:")) {
              String shapeInfo = line.substring("# Shape:".length()).trim();
              if (shapeInfo.contains("Plane")) {
                isPlane = true;
              }
              name = shapeInfo;
              } else if (line.startsWith("# Transform:")) {
              String transformStr = line.substring("# Transform:".length()).trim();
              transformStr = transformStr.replace("transform = ", "");
              transformStr = transformStr.replace(";", "");
              try {
                transform = Matrix4.createMatrixFromString(transformStr);
                } catch (Exception ex) {
                transform = Matrix4.identity();
              }
            }
            continue;
          }
          
          if (line.startsWith("v ")) {
            String[] parts = line.split("\\s+");
            if (parts.length >= 4) {
              try {
                vertices.add(new Point3(
                    Double.parseDouble(parts[1]),
                    Double.parseDouble(parts[2]),
                    Double.parseDouble(parts[3])
                ));
              } catch (NumberFormatException ex) {}
            }
            continue;
          }
          
          if (line.startsWith("f ")) {
            String[] parts = line.split("\\s+");
            if (parts.length >= 4) {
              try {
                int i1 = Integer.parseInt(parts[1]) - 1;
                int i2 = Integer.parseInt(parts[2]) - 1;
                int i3 = Integer.parseInt(parts[3]) - 1;
                
                if (i1 >= 0 && i1 < vertices.size() &&
                  i2 >= 0 && i2 < vertices.size() &&
                  i3 >= 0 && i3 < vertices.size()) {
                  triangles.add(new Triangle(
                      vertices.get(i1),
                      vertices.get(i2),
                      vertices.get(i3)
                  ));
                }
              } catch (NumberFormatException ex) {}
            }
            continue;
          }
          
          if (line.startsWith("material = ")) {
            inMaterial = true;
            materialBlock = new StringBuilder();
            materialBlock.append(line).append("\n");
            String rest = line.substring("material = ".length()).trim();
            materialBraceCount = 0;
            for (char c : rest.toCharArray()) {
              if (c == '{') materialBraceCount++;
              if (c == '}') materialBraceCount--;
            }
            continue;
          }
          
          if (inMaterial) {
            materialBlock.append(line).append("\n");
            for (char c : line.toCharArray()) {
              if (c == '{') materialBraceCount++;
              if (c == '}') materialBraceCount--;
            }
            if (materialBraceCount <= 0) {
              inMaterial = false;
              String materialText = materialBlock.toString().trim();
              try {
                String[] parts = materialText.split("\\s+");
                if (parts.length >= 3) {
                  String matType = parts[2];  // parts[1] = "=", parts[2] = "CheckerboardMaterial"
                  
                  if (matType.endsWith("Material")) {
                    matType = matType.substring(0, matType.length() - materlen);
                  }
                  
                  System.out.println("Material type: " + matType);
                  Material newMaterial = Utilities.createMaterialFromText(matType, materialText);
                  if (newMaterial != null) {
                    material = newMaterial;
                    System.out.println("Material created for " + name + ": " + matType
                    + " (actual class: " + newMaterial.getClass().getSimpleName() + ")");
                    } else {
                    System.err.println("Failed to create material for " + name + ", using Amber");
                    material = new AmberMaterial();
                  }
                }
                } catch (Exception ex) {
                System.err.println("Material error for " + name + ": " + ex.getMessage());
                material = new AmberMaterial();
              }
            }
            continue;
          }
          
          if (line.startsWith("shadowColor = ")) {
            shadowColor = Utilities.parseColor(line);
            } else if (line.startsWith("shadowBias = ")) {
            shadowBias = Utilities.parseDouble(line);
            } else if (line.startsWith("isVisible = ")) {
            isVisible = Utilities.parseBoolean(line);
            } else if (line.startsWith("isShadowEnable = ")) {
            isShadowEnable = Utilities.parseBoolean(line);
            } else if (line.startsWith("isShadowOnly = ")) {
            isShadowOnly = Utilities.parseBoolean(line);
            } else if (line.startsWith("isReflective = ")) {
            isReflective = Utilities.parseBoolean(line);
            } else if (line.startsWith("isRefractive = ")) {
            isRefractive = Utilities.parseBoolean(line);
            } else if (line.startsWith("isVisibleSpecial = ")) {
            isVisibleSpecial = Utilities.parseBoolean(line);
            } else if (line.startsWith("otherAnimationInfo = ")) {
            otherAnimationInfo = Utilities.parseString(block, "otherAnimationInfo");
            } else if (line.startsWith("firstAnim_transform = ")) {
            String animStr = line.substring("firstAnim_transform = ".length());
            try {
              firstAnim = Matrix4.createMatrixFromString(animStr);
            } catch (Exception ex) {}
            } else if (line.startsWith("secondAnim_transform = ")) {
            String animStr = line.substring("secondAnim_transform = ".length());
            try {
              secondAnim = Matrix4.createMatrixFromString(animStr);
            } catch (Exception ex) {}
          }
        }
        
        if (material == null) {
          material = new AmberMaterial();
          System.out.println("No material found for " + name + ", using Amber");
        }
        
        if (isPlane) {
          Plane plane = new Plane(new Point3(0, 0, 0), new Vector3(0, 1, 0));
          plane.setName(name);
          plane.setTransform(transform);
          material.setObjectTransform(transform.inverse());
          plane.setMaterial(material);
          
          plane.setShadowColor(shadowColor);
          plane.setShadowBias(shadowBias);
          plane.setVisible(isVisible);
          plane.setShadowEnable(isShadowEnable);
          plane.setShadowOnly(isShadowOnly);
          plane.setReflective(isReflective);
          plane.setRefractive(isRefractive);
          plane.setVisibleSpecial(isVisibleSpecial);
          plane.setOtherAnimationInfo(otherAnimationInfo);
          plane.setAnimationTransforms(new Matrix4[]{firstAnim, secondAnim});
          
          result.add(plane);
          System.out.println("LOADED: " + name + " with " + material.getClass().getSimpleName());
          } else if (!triangles.isEmpty()) {
          Mesh mesh = new Mesh(triangles);
          mesh.setName(name);
          mesh.setTransform(transform);
          material.setObjectTransform(transform.inverse());
          mesh.setMaterial(material);
          
          mesh.setShadowColor(shadowColor);
          mesh.setShadowBias(shadowBias);
          mesh.setVisible(isVisible);
          mesh.setShadowEnable(isShadowEnable);
          mesh.setShadowOnly(isShadowOnly);
          mesh.setReflective(isReflective);
          mesh.setRefractive(isRefractive);
          mesh.setVisibleSpecial(isVisibleSpecial);
          mesh.setOtherAnimationInfo(otherAnimationInfo);
          mesh.setAnimationTransforms(new Matrix4[]{firstAnim, secondAnim});
          
          result.add(mesh);
          System.out.println("LOADED: " + name + " with " + triangles.size() + " triangles and " + material.getClass().getSimpleName());
        }
      }
      } catch (Exception ex) {
      ex.printStackTrace();
    }
    
    return result;
  }
  //############
  
  private boolean isSectionStart(String line) {
    if (line.startsWith("Camera")) return true;
    if (line.startsWith("Renderer Settings")) return true;
    if (line.contains("Light") && line.endsWith("{")) return true;
    //if (Utilities.isLightLine(line)) return true;
    if (Utilities.isShapeLine(line)) return true;
    if (Utilities.isTextAddInfoLine(line)) return true;
    return false;
  }
  
  private void parseSection(String content) {
    String firstLine = content.split("\n")[0].trim();
    
    if (firstLine.startsWith("Camera")) {
      parseCamera(content);
      } else if (firstLine.startsWith("Renderer Settings")) {
      parseRenderer(content);
      } else if (firstLine.contains("Light")) {
      parseLight(content);
      } else if (Utilities.isShapeLine(firstLine)) {
      parseShape(content);
      } else if (firstLine.startsWith("TextAddInfo")) {
      parseTextAddInfo(content);
    }
  }
  
  private void parseCamera(String content) {
    try {
      Point3 position = Utilities.parsePoint3(content, "position");
      Point3 lookAt = Utilities.parsePoint3(content, "lookAt");
      Vector3 upVector = Utilities.parseVector3(content, "upVector");
      double fov = Utilities.parseDouble(content, "fov");
      boolean orthographic = Utilities.parseBoolean(content, "orthographic");
      int maxRecursionDepth = Utilities.parseInt(content, "maxRecursionDepth");
      int ssg = Utilities.parseInt(content, "ssGridCount");
      Point3 a1p = Utilities.parsePoint3(content, "firstAnimationPoint");
      Point3 a2p = Utilities.parsePoint3(content, "secondAnimationPoint");
      boolean reflective = Utilities.parseBoolean(content, "reflective");
      boolean refractive = Utilities.parseBoolean(content, "refractive");
      boolean shadowsEnabled = Utilities.parseBoolean(content, "shadowsEnabled");
      boolean selfShadowsEnabled = Utilities.parseBoolean(content, "selfShadowsEnabled");
      boolean useBackgroundColor = Utilities.parseBoolean(content, "useBackgroundColor");
      
      camera.setCameraPosition(position);
      camera.setLookAt(lookAt);
      camera.setUpVector(upVector);
      camera.setFov(fov);
      camera.setOrthographic(orthographic);
      camera.setMaxRecursionDepth(maxRecursionDepth);
      camera.setSupersamplingGrid(ssg);
      camera.setAnimationPoints(new Point3[]{a1p, a2p});
      camera.setReflective(reflective);
      camera.setRefractive(refractive);
      camera.setShadowsEnabled(shadowsEnabled);
      camera.setSelfShadowsEnabled(selfShadowsEnabled);
      camera.setUseBackgroundColor(useBackgroundColor);
      
      System.out.println("Camera parsed: " + position);
      } catch (Exception e) {
      System.err.println("Camera parse error: " + e.getMessage());
    }
  }
  
  private void parseRenderer(String content) {
    try {
      width = Utilities.parseInt(content, "width");
      height = Utilities.parseInt(content, "height");
      bgColor = Utilities.parseColor(content, "backgroundColor");
      
      System.out.println("Renderer parsed: " + width + "x" + height);
      } catch (Exception e) {
      System.err.println("Renderer parse error: " + e.getMessage());
    }
  }
  
  private void parseLight(String content) {
    try {
      String[] lines = content.split("\n");
      String firstLine = lines[0].trim();
      String[] header = firstLine.split("\\s+");
      
      if (header.length < 2) {
        System.err.println("Light parse error: malformed header -> " + firstLine);
        return;
      }
      
      String lightType = header[0];
      String lightName = header[1];
      
      final String LIGHT_SUFFIX = "Light";
      if (lightType.endsWith(LIGHT_SUFFIX)) {
        lightType = lightType.substring(0, lightType.length() - LIGHT_SUFFIX.length());
      }
      
      Light light = Utilities.createLightFromText(lightType, content);
      if (light != null) {
        //lights.put(lightName, light);
        String uniqueName = lightName + "_" + lights.size();
        lights.put(uniqueName, light);
        System.out.println("Light parsed: " + lightName
          + " (type: " + lightType
        + ", class: " + light.getClass().getSimpleName() + ")");
        } else {
        System.err.println("Light parse error: createLightFromText returned null for type '"
        + lightType + "'");
      }
      } catch (Exception e) {
      System.err.println("Light parse error: " + e.getMessage());
    }
  }
  
  private void parseShape(String content) {
    try {
      EMShape shape = null;
      String shapeType = "";
      String originalName = "";
      
      String[] lines = content.split("\n");
      if (lines.length > 0) {
        String firstLine = lines[0].trim();
        String[] parts = firstLine.split("\\s+");
        if (parts.length >= 2) {
          shapeType = parts[0];
          originalName = parts[1];
        }
      }
      
      boolean isCSG = shapeType.contains("CSG");
      if (shapeType.equalsIgnoreCase("Mesh")) {
        shape = parseMeshShape(content);
        if (shape == null) return;
        
        String uniqueName = originalName + "_" + (shapeCounter++);
        shapes.put(uniqueName, shape);
        } else if (isCSG) {
        //content = content.replaceAll(";///", ";").replaceAll("///", ""); //TEST
        shape = parseCSGShape(content);
        if (shape == null) return;
        
        // if (shape instanceof CSGShape) {
        // CSGShape csg = (CSGShape) shape;
        //
        //  if (csg.getLeft() != null && csg.getLeft().getMaterial() != null) {
        //      Matrix4 leftInv = csg.getLeft().getTransform().inverse();
        //      csg.getLeft().getMaterial().setObjectTransform(leftInv);
        //  }
        //
        //  if (csg.getRight() != null && csg.getRight().getMaterial() != null) {
        //     Matrix4 rightInv = csg.getRight().getTransform().inverse();
        //      csg.getRight().getMaterial().setObjectTransform(rightInv);
        //  }
        //
        //   if (csg.getMaterial() != null) {
        //      Matrix4 csgInv = csg.getTransform().inverse();
        //      csg.getMaterial().setObjectTransform(csgInv);
        //   }
        //  } //TEST
        
        
        String uniqueName = originalName + "_" + (shapeCounter++);
        shapes.put(uniqueName, shape);
        } else {
        shape = Utilities.createShapeFromText(shapeType, content);
        if (shape != null) {
          Matrix4 transform = parseTransformFromContent(content);
          shape.setTransform(transform);
          
          Material material = extractMaterialFromShape(content);
          if (material != null) {
            material.setObjectTransform(transform.inverse());
            shape.setMaterial(material);
          }
          
          String uniqueName = originalName + "_" + (shapeCounter++);
          shapes.put(uniqueName, shape);
        }
      }
      
      } catch (Exception e) {
      System.err.println("Shape parse error: " + e.getMessage());
    }
  }
  
  /**
   * Parse Mesh shape from content
   */
  private Mesh parseMeshShape(String content) {
    try {
      java.util.List<Point3> vertices = new ArrayList<>();
      java.util.List<Triangle> triangles = new ArrayList<>();
      String meshName = "mesh";
      Matrix4 transform = Matrix4.identity();
      Matrix4 firstAnim = Matrix4.identity();
      Matrix4 secondAnim = Matrix4.identity();
      String otherAnimationInfo = "veofr,0e0fr,veofr";
      int shadowColor = 0xFF000000;
      double shadowBias = 0.001;
      boolean isVisibleSpecial = true;
      boolean isVisible = true;
      boolean isShadowEnable = true;
      boolean isShadowOnly = false;
      boolean isReflective = true;
      boolean isRefractive = true;
      Material material = null;
      
      String[] lines = content.split("\n");
      final int linesLength = lines.length;
      
      for (int i = 0; i < linesLength; i++) {
        String line = lines[i].trim();
        
        if (line.startsWith("v ")) {
          String[] parts = line.split("\\s+");
          if (parts.length >= 4) {
            try {
              double x = Double.parseDouble(parts[1]);
              double y = Double.parseDouble(parts[2]);
              double z = Double.parseDouble(parts[3]);
              vertices.add(new Point3(x, y, z));
            } catch (NumberFormatException ex) {}
          }
          } else if (line.startsWith("f ")) {
          String[] parts = line.split("\\s+");
          if (parts.length >= 4) {
            try {
              int i1 = Integer.parseInt(parts[1]) - 1;
              int i2 = Integer.parseInt(parts[2]) - 1;
              int i3 = Integer.parseInt(parts[3]) - 1;
              if (i1 >= 0 && i1 < vertices.size() &&
                i2 >= 0 && i2 < vertices.size() &&
                i3 >= 0 && i3 < vertices.size()) {
                triangles.add(new Triangle(
                    vertices.get(i1),
                    vertices.get(i2),
                    vertices.get(i3)
                ));
              }
            } catch (NumberFormatException ex) {}
          }
          } else if (line.startsWith("name = ")) {
          meshName = line.substring("name = ".length()).replace(";", "").trim();
          } else if (line.startsWith("transform = ")) {
          String transformStr = line.substring("transform = ".length()).replace(";", "").trim();
          try {
            transform = Matrix4.createMatrixFromString(transformStr);
          } catch (Exception ex) {}
          } else if (line.startsWith("firstAnim_")) {
          String animStr = line.substring(line.indexOf("=") + 1).replace(";", "").trim();
          try {
            firstAnim = Matrix4.createMatrixFromString(animStr);
          } catch (Exception ex) {}
          } else if (line.startsWith("secondAnim_")) {
          String animStr = line.substring(line.indexOf("=") + 1).replace(";", "").trim();
          try {
            secondAnim = Matrix4.createMatrixFromString(animStr);
          } catch (Exception ex) {}
          } else if (line.startsWith("otherAnimationInfo = ")) {
          otherAnimationInfo = line.substring("otherAnimationInfo = ".length()).replace(";", "").trim();
          } else if (line.startsWith("shadowColor = ")) {
          String colorStr = line.substring("shadowColor = ".length()).replace(";", "").trim();
          try {
            shadowColor = Utilities.parseColor("shadowColor = " + colorStr);
          } catch (Exception ex) {}
          } else if (line.startsWith("shadowBias = ")) {
          String biasStr = line.substring("shadowBias = ".length()).replace(";", "").trim();
          try {
            shadowBias = Double.parseDouble(biasStr);
          } catch (NumberFormatException ex) {}
          } else if (line.startsWith("isVisibleSpecial = ")) {
          isVisibleSpecial = Boolean.parseBoolean(line.substring("isVisibleSpecial = ".length()).replace(";", "").trim());
          } else if (line.startsWith("isVisible = ")) {
          isVisible = Boolean.parseBoolean(line.substring("isVisible = ".length()).replace(";", "").trim());
          } else if (line.startsWith("isShadowEnable = ")) {
          isShadowEnable = Boolean.parseBoolean(line.substring("isShadowEnable = ".length()).replace(";", "").trim());
          } else if (line.startsWith("isShadowOnly = ")) {
          isShadowOnly = Boolean.parseBoolean(line.substring("isShadowOnly = ".length()).replace(";", "").trim());
          } else if (line.startsWith("isReflective = ")) {
          isReflective = Boolean.parseBoolean(line.substring("isReflective = ".length()).replace(";", "").trim());
          } else if (line.startsWith("isRefractive = ")) {
          isRefractive = Boolean.parseBoolean(line.substring("isRefractive = ".length()).replace(";", "").trim());
        }
      }
      
      if (triangles.isEmpty()) {
        System.err.println("No triangles found in Mesh");
        return null;
      }
      
      Mesh mesh = new Mesh(triangles);
      mesh.setName(meshName);
      mesh.setTransform(transform);
      mesh.setAnimationTransforms(new Matrix4[]{firstAnim, secondAnim});
      mesh.setOtherAnimationInfo(otherAnimationInfo);
      mesh.setShadowColor(shadowColor);
      mesh.setShadowBias(shadowBias);
      mesh.setVisibleSpecial(isVisibleSpecial);
      mesh.setVisible(isVisible);
      mesh.setShadowEnable(isShadowEnable);
      mesh.setShadowOnly(isShadowOnly);
      mesh.setReflective(isReflective);
      mesh.setRefractive(isRefractive);
      
      material = extractMaterialFromShape(content);
      if (material != null) {
        material.setObjectTransform(transform.inverse());
        mesh.setMaterial(material);
      }
      
      System.out.println("Parsed Mesh: " + meshName + " with " + triangles.size() + " triangles");
      return mesh;
      
      } catch (Exception e) {
      System.err.println("Mesh parse error: " + e.getMessage());
      e.printStackTrace();
      return null;
    }
  }
  
  private void parseSections(java.util.List<String> lines) {
    StringBuilder currentSection = new StringBuilder();
    int braceCount = 0;
    boolean inSection = false;
    
    for (int i = 0; i < lines.size(); i++) {
      String line = lines.get(i);
      if (line.equals("-END-")) break;
      
      if (!inSection && isSectionStart(line)) {
        inSection = true;
        currentSection = new StringBuilder();
        braceCount = 0;
      }
      
      if (inSection) {
        currentSection.append(line).append("\n");
        for (char c : line.toCharArray()) {
          if (c == '{') braceCount++;
          if (c == '}') braceCount--;
        }
        
        if (braceCount == 0 && currentSection.length() > 0) {
          parseSection(currentSection.toString());
          inSection = false;
        }
      }
    }
  }
  
  private EMShape parseCSGShape(String content) {
    return Utilities.parseCSGShape(content);
  }
  
  private Matrix4 parseTransformFromContent(String content) {
    try {
      String transformStr = Utilities.extractValue(content, "transform");
      if (transformStr == null) return Matrix4.identity();
      
      return Matrix4.createMatrixFromString(transformStr);
      
      } catch (Exception e) {
      System.err.println("Transform parse error: " + e.getMessage());
      return Matrix4.identity();
    }
  }
  
  /**
   * Parses the custom toString output and reconstructs a TextAddInfo object.
   * Compatible with Java 6 and above.
   *
   * @param content The string content generated by toString().
   * @return A new TextAddInfo object, or null if the content is invalid or doesn't start with "TextAddInfo".
   */
  private void parseTextAddInfo(String content) {
    // Null and basic prefix validation
    if (content == null || !content.trim().startsWith("TextAddInfo")) {
      return;
    }
    
    // Default values to hold parsed data
    String fontFamily = "Arial";
    ImageCoordinates imageCoordinates = null;//new ImageCoordinates("", 0, 0, 1, 1);
    int fontStyle = 0;
    int fontSize = 12;
    Color color = Color.BLACK;
    double rotate = 0.0;
    String text = "";
    int x = 0;
    int y = 0;
    
    // Split content line by line for safe parsing
    String[] lines = content.split("\n");
    for (int i = 0; i < lines.length; i++) {
      String line = lines[i].trim();
      
      // Skip empty lines or brackets
      if (line.isEmpty() || line.startsWith("TextAddInfo") || line.equals("}")) {
        continue;
      }
      
      // Find the key and value separated by '='
      int eqIndex = line.indexOf('=');
      if (eqIndex == -1) {
        continue;
      }
      
      String key = line.substring(0, eqIndex).trim();
      // Remove trailing semicolon if present
      String value = line.substring(eqIndex + 1).trim();
      value = value.replace("\"", "");
      if (value.endsWith(";")) {
        value = value.substring(0, value.length() - 1).trim();
      }
      
      try {
        if ("fontFamily".equals(key)) {
          fontFamily = value;
          } else if ("fontStyle".equals(key)) {
          fontStyle = Integer.parseInt(value);
          } else if ("fontSize".equals(key)) {
          fontSize = Integer.parseInt(value);
          } else if ("imageCoordinates".equals(key)) {
          imageCoordinates = Utilities.createImageCoordinates(value);
          } else if ("color".equals(key)) {
          if (!"null".equals(value) && value.startsWith("0x")) {
            // Parse unsigned hex string safely for ARGB (Java 6 compatible)
            long argb = Long.parseLong(value.substring(2), 16);
            color = new Color((int) argb, true); // true enables alpha channel
            } else {
            color = null;
          }
          } else if ("rotate".equals(key)) {
          rotate = Double.parseDouble(value);
          } else if ("text".equals(key)) {
          // Strip the surrounding double quotes
          if (value.startsWith("\"") && value.endsWith("\"") && value.length() >= 2) {
            text = value.substring(1, value.length() - 1);
            } else {
            text = value;
          }
          } else if ("x".equals(key)) {
          x = Integer.parseInt(value);
          } else if ("y".equals(key)) {
          y = Integer.parseInt(value);
        }
        } catch (NumberFormatException e) {
        // Bad format in a line? Skip or log. Keeping it safe.
        e.printStackTrace();
        return;
      }
    }
    
    // Reconstruct Font object from parsed details
    Font parsedFont = "null".equals(fontFamily) ? null : new Font(fontFamily, fontStyle, fontSize);
    
    TextAddInfo tf = new TextAddInfo(imageCoordinates, parsedFont, color, rotate, text, x, y);
    tInfos.add(tf);
  }
  
  private Material extractMaterialFromShape(String shapeContent) {
    try {
      int materialStart = shapeContent.indexOf("material = ");
      if (materialStart < 0) return null;
      
      String remaining = shapeContent.substring(materialStart + "material = ".length());
      int braceStart = remaining.indexOf("{");
      if (braceStart < 0) return null;
      
      int braceCount = 1;
      int currentPos = braceStart + 1;
      
      while (currentPos < remaining.length() && braceCount > 0) {
        char c = remaining.charAt(currentPos);
        if (c == '{') braceCount++;
        if (c == '}') braceCount--;
        currentPos++;
      }
      
      if (braceCount == 0) {
        String materialBlock = "material = " + remaining.substring(0, currentPos);
        return parseMaterialContent(materialBlock);
      }
      } catch (Exception e) {
      System.err.println("Material extraction error: " + e.getMessage());
    }
    return null;
  }
  
  private Material parseMaterialContent(String content) {
    try {
      String cleanContent = content.replace("material = ", "").trim();
      String[] lines = cleanContent.split("\n");
      if (lines.length == 0) return new AmberMaterial();
      
      String firstLine = lines[0].trim();
      String materialType = firstLine.split(" ")[0];
      
      // === FIX: aynı suffix temizliği burada da gerekli, çünkü bu metod da
      // .txt sahne dosyalarındaki "material = XxxMaterial xxxmaterial { ... }"
      // formatından "Material" suffix'li tip ismini okuyor.
      if (materialType.endsWith("Material")) {
        materialType = materialType.substring(0, materialType.length() - "Material".length());
      }
      
      System.out.println("Parsing material: " + materialType);
      
      return Utilities.createMaterialFromText(materialType, cleanContent);
      
      } catch (Exception e) {
      System.err.println("Material parse error: " + e.getMessage());
      e.printStackTrace();
    }
    
    return new AmberMaterial();
  }
  
  private void buildScene() {
    sceneLights.addAll(lights.values());
    sceneShapes.addAll(shapes.values());
    
    System.out.println("Scene built with " + sceneShapes.size() + " shapes and " + sceneLights.size() + " lights");
    
    for (EMShape shape : sceneShapes) {
      System.out.println("Scene shape: " + shape.getClass().getSimpleName());
    }
  }
  
  private BufferedImage render() {
    try {
      Scene scene = new Scene();
      
      System.out.println("Adding " + sceneShapes.size() + " shapes to scene");
      for (EMShape shape : sceneShapes) {
        scene.addShape(shape);
        System.out.println("Added to scene: " + shape.getClass().getSimpleName());
      }
      
      System.out.println("Adding " + sceneLights.size() + " lights to scene");
      for (Light light : sceneLights) {
        scene.addLight(light);
      }
      
      MuratRayTracer tracer = new MuratRayTracer(scene, width, height, bgColor);
      tracer.setCamera(camera);
      
      System.out.println("Starting render...");
      BufferedImage result = tracer.render();
      
      final int tsize = tInfos.size();
      for (int i = 0; i < tsize; i++) {
        TextAddInfo tf = tInfos.get(i);
        if (tf == null) continue;
        tf.drawText(result);
      }
      
      System.out.println("Render completed");
      
      return result;
      } catch (Exception e) {
      System.err.println("Render error: " + e.getMessage());
      e.printStackTrace();
      
      BufferedImage errorImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
      Graphics2D g = errorImage.createGraphics();
      g.setColor(Color.BLACK);
      g.fillRect(0, 0, width, height);
      g.setColor(Color.RED);
      g.drawString("Render Error: " + e.getMessage(), 10, 20);
      g.dispose();
      return errorImage;
    }
  }
  
  public Camera getCamera() { return camera; }
  public int getBackgroundColor() { return bgColor; }
  public int getWidth() { return width; }
  public int getHeight() { return height; }
  public Map<String, EMShape> getShapes() { return shapes; }
  public Map<String, Light> getLights() { return lights; }
  public java.util.List<EMShape> getSceneShapes() { return sceneShapes; }
  public java.util.List<Light> getSceneLights() { return sceneLights; }
  public java.util.List<TextAddInfo> getTextAddInfos() { return tInfos; }
  
}
