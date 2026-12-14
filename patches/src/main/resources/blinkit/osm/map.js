/* Locally bundled MapLibre renderer. No native bridge exposed to JavaScript. */
(function () {
    'use strict';
    let map = null, data = {markers:[],lines:[]}, hasTiles = false, fatal = false;
    let independent=false, serial=-1, revision=0, lastLayout='', layoutOnly=false, preview=false;
    let reviewHome=null, reviewPin=null, reviewSize='', lastBrowse=0, labelCount=-1, assetErrors=0;
    function applyReviewMarker() {
        if(!preview||!map)return;
        const point=data.markers[0];
        if(!Array.isArray(point)||point.length!==2){
            if(reviewPin){reviewPin.remove();reviewPin=null;}
            return;
        }
        if(!reviewPin)reviewPin=new maplibregl.Marker({color:'#e9ab00',draggable:false});
        reviewPin.setLngLat(point).addTo(map);
    }
    function applyFeatures() {
        applyReviewMarker();
        if (!map || !map.getSource('vts-data')) return;
        const features = [];
        for (const line of data.lines) if (Array.isArray(line) && line.length >= 2) {
            features.push({type:'Feature',properties:{kind:'route'},geometry:{type:'LineString',coordinates:line}});
        }
        for (const point of preview?[]:data.markers) if (Array.isArray(point) && point.length === 2) {
            features.push({type:'Feature',properties:{kind:'marker'},geometry:{type:'Point',coordinates:point}});
        }
        map.getSource('vts-data').setData({type:'FeatureCollection',features});
    }
    function padding(c) {
        const x=(c.x-.5)*window.innerWidth*2, y=(c.y-.5)*window.innerHeight*2;
        return {left:Math.max(0,x),right:Math.max(0,-x),top:Math.max(0,y),bottom:Math.max(0,-y)};
    }
    function placeAttribution(c) {
        const a=document.getElementById('attribution');
        if(!a)return;
        a.style.top=preview?'4px':'auto';
        a.style.bottom=preview?'auto':(padding(c).bottom+4)+'px';
    }
    // Add text-only labels for named features omitted by the standard icon
    // filters. Collision detection still avoids overlapping existing labels.
    // Only real names from the provider's vector tiles are rendered.
    function reviewLabels(){
        if(!preview||!map.getSource('openmaptiles'))return;
        const style=map.getStyle();
        const named=['coalesce',['get','name:en'],['get','name_en'],['get','name'],''];
        const fontLayer=style.layers.find(l=>l.type==='symbol'&&Array.isArray(l.layout?.['text-font'])&&l.layout['text-font'].every(x=>typeof x==='string'));
        const font=fontLayer?fontLayer.layout['text-font']:['Noto Sans Regular'];
        for(const l of style.layers){
            if(l.type==='symbol'&&l.layout?.['text-field']&&l.layout?.['icon-image']){
                try{map.setLayoutProperty(l.id,'icon-optional',true);}catch(e){}
            }
        }
        for(const item of [
            {id:'vts-review-roads',layer:'transportation_name',min:14,placement:'line',color:'#44403b',size:12},
            {id:'vts-review-places',layer:'place',min:12,placement:'point',color:'#36332f',size:13},
            {id:'vts-review-pois',layer:'poi',min:15,placement:'point',color:'#42665a',size:11}
        ]){
            try{
                if(!map.getLayer(item.id))map.addLayer({id:item.id,type:'symbol',source:'openmaptiles','source-layer':item.layer,minzoom:item.min,
                    filter:['!=',named,''],
                    layout:{'symbol-placement':item.placement,'text-field':named,'text-font':font,'text-size':item.size,'text-padding':3,'text-max-width':9},
                    paint:{'text-color':item.color,'text-halo-color':'#ffffff','text-halo-width':1.2}});
            }catch(e){}
        }
    }
    function resetPreview(){
        if(!preview||!map||!reviewHome)return;
        map.jumpTo({center:reviewHome.center,zoom:reviewHome.zoom,bearing:0,pitch:0});
    }
    function resizePreview(){
        if(!preview||!map)return;
        const size=window.innerWidth+'/'+window.innerHeight;
        if(size!==reviewSize){reviewSize=size;map.resize();}
    }
    function camera(c) {
        if (fatal || !Array.isArray(c.center) || !Number.isFinite(c.zoom)) return;
        preview=c.preview===true;
        placeAttribution(c);
        const options={center:c.center,zoom:Math.max(0,Math.min(24,c.zoom)),bearing:c.bearing,pitch:0,padding:padding(c)};
        if(preview)reviewHome={center:c.center.slice(),zoom:options.zoom};
        const controls=document.getElementById('review-controls');
        if(controls)controls.hidden=!preview;
        independent = Number.isInteger(c.serial);
        if (independent) serial=c.serial;
        if (!map) {
            try {
                map=new maplibregl.Map(Object.assign({
                    container:'map',style:'https://tiles.openfreemap.org/styles/liberty',
                    interactive:(independent || preview) && c.interactive,attributionControl:false,renderWorldCopies:false,
                    dragRotate:false,pitchWithRotate:false,touchPitch:false,
                    maxZoom:24,fadeDuration:0
                },options));
                if(preview){
                    map.touchZoomRotate.disableRotation();
                    map.on('movestart',function(){lastBrowse=Date.now();});
                    map.on('moveend',function(){lastBrowse=Date.now();});
                }
                if (independent) {
                    map.touchZoomRotate.disableRotation();
                    map.on('moveend',function(){if(!layoutOnly)revision++;});
                }
                map.on('load',function(){
                    map.addSource('vts-data',{type:'geojson',data:{type:'FeatureCollection',features:[]}});
                    map.addLayer({id:'vts-route',type:'line',source:'vts-data',filter:['==',['geometry-type'],'LineString'],layout:{'line-cap':'round','line-join':'round'},paint:{'line-color':'#278548','line-width':4}});
                    map.addLayer({id:'vts-marker',type:'circle',source:'vts-data',filter:['==',['geometry-type'],'Point'],paint:{'circle-radius':7,'circle-color':'#258449','circle-stroke-width':2,'circle-stroke-color':'#ffffff'}});
                    reviewLabels();
                    applyFeatures();
                });
                map.on('sourcedata',function(e){if(e.sourceId !== 'vts-data' && e.tile && e.isSourceLoaded) hasTiles=true;});
                map.on('idle',function(){
                    if(map.isStyleLoaded() && map.areTilesLoaded() && !fatal)hasTiles=true;
                    if(preview)try{
                        const ids=map.getStyle().layers.filter(l=>l.type==='symbol'&&l.layout?.['text-field']).map(l=>l.id);
                        labelCount=ids.length?map.queryRenderedFeatures({layers:ids}).length:0;
                    }catch(e){}
                });
                map.on('error',function(){if(preview)assetErrors=Math.min(999,assetErrors+1);});
                map.on('webglcontextlost',function(){fatal=true;hasTiles=false;});
            } catch(e) { fatal=true; }
        } else {
            try { map.resize(); map.jumpTo(options); } catch(e) { fatal=true; }
        }
    }
    function selection(c) {
        if(fatal) return {fatal:true};
        if (!independent || !map) return null;
        const key=[c.x,c.y,window.innerWidth,window.innerHeight,c.locked].join('/');
        if(key!==lastLayout) {
            placeAttribution(c);
            layoutOnly=true;
            try {
            map.resize();
            // Preserve the coordinate under the existing native pin when the
            // sheet changes size; never recenter on the old Google camera.
            map.jumpTo({center:map.getCenter(),padding:padding(c)});
            if(c.locked) {map.dragPan.disable();map.touchZoomRotate.disable();map.doubleClickZoom.disable();}
            else {map.dragPan.enable();map.touchZoomRotate.enable();map.touchZoomRotate.disableRotation();map.doubleClickZoom.enable();}
            lastLayout=key;
            } finally { layoutOnly=false; }
        }
        const point=map.unproject([window.innerWidth*c.x,window.innerHeight*c.y]);
        return {serial:serial,revision:revision,lat:point.lat,lon:((point.lng+180)%360+360)%360-180,zoom:map.getZoom(),
            moving:map.isMoving(),ready:ready(),settled:settled()};
    }
    // A transient tile request must not hide an already painted map.
    function ready(){return !!(map && hasTiles && !fatal);}
    function settled(){return ready() && map.isStyleLoaded() && map.areTilesLoaded();}
    const reset=document.getElementById('review-reset');
    if(reset&&reset.addEventListener)reset.addEventListener('click',resetPreview);
    const plus=document.getElementById('review-plus'),minus=document.getElementById('review-minus');
    if(plus&&plus.addEventListener)plus.addEventListener('click',()=>{if(preview&&map)map.zoomIn();});
    if(minus&&minus.addEventListener)minus.addEventListener('click',()=>{if(preview&&map)map.zoomOut();});
    window.vtsMap = {
        camera:camera,
        features:function(f){data=f;applyFeatures();},
        ready:ready, settled:settled, selection:selection, failed:function(){return fatal;},
        resizePreview:resizePreview, reviewStats:function(){return {labels:labelCount,errors:assetErrors};}, browsing:function(){return !!(preview&&map&&(map.isMoving()||Date.now()-lastBrowse<8000));}, resetPreview:resetPreview
    };
})();
