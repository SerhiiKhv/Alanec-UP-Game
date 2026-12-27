package android.graphics; public class Paint{public enum Align{CENTER}public enum Style{FILL,STROKE}public enum Cap{ROUND}
public static final int ANTI_ALIAS_FLAG=1,FILTER_BITMAP_FLAG=2;
public Paint(int flags){} java.awt.Color color;Style style;Shader shader;float width,sz,alpha=1;
public void setAlpha(int i){alpha=i/255f;} public void setColorFilter(LightingColorFilter f){}
public void setColor(int c){color=new java.awt.Color(c,true);}public void setStyle(Style s){style=s;}public void setShader(Shader s){shader=s;}public void setStrokeWidth(float x){width=x;}
public void setTextAlign(Align a){}public void setStrokeCap(Cap c){}public void setTypeface(Typeface f){}public void setTextSize(float x){sz=x;}public void setShadowLayer(float a,float b,float d,int c){}public void clearShadowLayer(){}
public static class FontMetrics{public float ascent,descent;}public FontMetrics getFontMetrics(){FontMetrics m=new FontMetrics();m.ascent=-sz*.77f;m.descent=sz*.21f;return m;}
public float measureText(String s){return s.length()*sz*.6f;}}