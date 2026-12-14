/* Locally bundled MapLibre renderer. No native bridge exposed to JavaScript. */
(function () {
    'use strict';
    let map = null, data = {markers:[],lines:[]}, hasTiles = false, fatal = false;
    function applyFeatures() {
        if (!map || !map.getSource('vts-data')) return;
        const features = [];
        for (const line of data.lines) if (Array.isArray(line) && line.length >= 2) {
            features.push({type:'Feature',properties:{kind:'route'},geometry:{type:'LineString',coordinates:line}});
        }
        for (const point of data.markers) if (Array.isArray(point) && point.length === 2) {
            features.push({type:'Feature',properties:{kind:'marker'},geometry:{type:'Point',coordinates:point}});
        }
        map.getSource('vts-data').setData({type:'FeatureCollection',features});
    }
    function padding(c) {
        const x=(c.x-.5)*window.innerWidth*2, y=(c.y-.5)*window.innerHeight*2;
        return {left:Math.max(0,x),right:Math.max(0,-x),top:Math.max(0,y),bottom:Math.max(0,-y)};
    }
    function camera(c) {
        if (fatal || !Array.isArray(c.center) || !Number.isFinite(c.zoom)) return;
        const options={center:c.center,zoom:Math.max(0,Math.min(24,c.zoom)),bearing:c.bearing,pitch:0,padding:padding(c)};
        if (!map) {
            try {
                map=new maplibregl.Map(Object.assign({
                    container:'map',style:'https://tiles.openfreemap.org/styles/liberty',
                    interactive:false,attributionControl:false,renderWorldCopies:false,
                    maxZoom:24,fadeDuration:0
                },options));
                map.on('load',function(){
                    map.addSource('vts-data',{type:'geojson',data:{type:'FeatureCollection',features:[]}});
                    map.addLayer({id:'vts-route',type:'line',source:'vts-data',filter:['==',['geometry-type'],'LineString'],layout:{'line-cap':'round','line-join':'round'},paint:{'line-color':'#278548','line-width':4}});
                    map.addLayer({id:'vts-marker',type:'circle',source:'vts-data',filter:['==',['geometry-type'],'Point'],paint:{'circle-radius':7,'circle-color':'#258449','circle-stroke-width':2,'circle-stroke-color':'#ffffff'}});
                    applyFeatures();
                });
                map.on('sourcedata',function(e){if(e.sourceId !== 'vts-data' && e.tile && e.isSourceLoaded) hasTiles=true;});
                map.on('idle',function(){if(map.isStyleLoaded() && map.areTilesLoaded() && !fatal) hasTiles=true;});
                map.on('webglcontextlost',function(){fatal=true;hasTiles=false;});
            } catch(e) { fatal=true; }
        } else {
            try { map.resize(); map.jumpTo(options); } catch(e) { fatal=true; }
        }
    }
    window.vtsMap = {
        camera:camera,
        features:function(f){data=f;applyFeatures();},
        ready:function(){return !!(map && hasTiles && !fatal && map.isStyleLoaded() && map.areTilesLoaded());}
    };
})();
