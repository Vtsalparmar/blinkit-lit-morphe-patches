import dev.vtsal.blinkit.extension.OsmGeometry;
public class OsmGeometryTest {
    private static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        check(OsmGeometry.valid(22.7,72.8));
        check(!OsmGeometry.valid(Double.NaN,72.8));
        check(!OsmGeometry.valid(90,0));
        check(!OsmGeometry.valid(0,181));
        check(Math.abs(OsmGeometry.wrapLongitude(181)+179)<1e-9);
        check(Math.abs(OsmGeometry.mapLibreZoom(64,2,360.0*64/(512*1024))-9)<1e-9);
        check(Double.isNaN(OsmGeometry.mapLibreZoom(0,2,1)));
        double[][] p=OsmGeometry.decodePolyline("_p~iF~ps|U_ulLnnqC_mqNvxq`@");
        check(p!=null&&p.length==3);
        check(Math.abs(p[0][0]-38.5)<1e-9&&Math.abs(p[0][1]+120.2)<1e-9);
        check(Math.abs(p[2][0]-43.252)<1e-9&&Math.abs(p[2][1]+126.453)<1e-9);
        check(OsmGeometry.decodePolyline("_")==null);
        check(OsmGeometry.decodePolyline("!") == null);
        check(OsmGeometry.decodePolyline("") == null);
        double[] explicit=OsmGeometry.explicitCoordinate(java.util.Map.of("latitude","20.1","longitude",73.2));
        check(explicit!=null&&explicit[0]==20.1&&explicit[1]==73.2);
        check(OsmGeometry.explicitCoordinate(java.util.Map.of("latitude",20.1))==null);
        check(OsmGeometry.explicitCoordinate(java.util.Map.of("longitude",73.2))==null);
        check(OsmGeometry.explicitCoordinate(java.util.Map.of("latitude","NaN","longitude",73.2))==null);
        check(OsmGeometry.explicitCoordinate(java.util.Map.of("latitude",0,"longitude",0))==null);
        check(OsmGeometry.explicitCoordinate(java.util.Map.of("latitude",100,"longitude",73))==null);
        check(OsmGeometry.explicitCoordinate(java.util.Map.of("latitude",true,"longitude",73))==null);
        check(OsmGeometry.explicitCoordinate(null)==null);
        System.out.println("OSM geometry and explicit address coordinate checks passed");
    }
}
