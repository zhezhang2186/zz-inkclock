package com.example.einkclock

/**
 * 内置中国城市坐标库 —— 离线地名搜索，避免依赖国外 Nominatim 服务。
 * 格式：名称|纬度|经度|别名(逗号分隔，可空)
 */
object CityData {
    private val RAW = listOf(
        "北京|39.9042|116.4074|beijing,首都",
        "上海|31.2304|121.4737|shanghai,魔都",
        "天津|39.3434|117.3616|tianjin",
        "重庆|29.5630|106.5516|chongqing",
        "哈尔滨|45.8038|126.5349|haerbin,harbin",
        "长春|43.8171|125.3235|changchun",
        "沈阳|41.8057|123.4315|shenyang",
        "大连|38.9140|121.6147|dalian",
        "石家庄|38.0428|114.5149|shijiazhuang",
        "唐山|39.6305|118.1802|tangshan",
        "秦皇岛|39.9354|119.6005|qinhuangdao",
        "保定|38.8740|115.4646|baoding",
        "张家口|40.7687|114.8867|zhangjiakou",
        "太原|37.8706|112.5489|taiyuan",
        "大同|40.0768|113.3001|datong",
        "临汾|36.0881|111.5190|linfen",
        "呼和浩特|40.8426|111.7492|huhehaote,huhehaote",
        "包头|40.6573|109.8403|baotou",
        "赤峰|42.2590|118.9721|chifeng",
        "济南|36.6512|117.1201|jinan",
        "青岛|36.0671|120.3826|qingdao",
        "烟台|37.4638|121.4481|yantai",
        "潍坊|36.7069|119.1613|weifang",
        "淄博|36.8131|118.0550|zibo",
        "威海|37.5133|122.1206|weihai",
        "济宁|35.4140|116.5872|jining",
        "临沂|35.1042|118.3564|linyi",
        "泰安|36.1953|117.1933|taian",
        "日照|35.4159|119.5267|rizhao",
        "南京|32.0603|118.7969|nanjing",
        "栟茶|32.52284|120.89137|bancha,如东栟茶,南通栟茶",
        "苏州|31.2989|120.5853|suzhou",
        "无锡|31.4912|120.3119|wuxi",
        "常州|31.8107|119.9741|changzhou",
        "南通|32.0171|120.8944|nantong",
        "徐州|34.2058|117.2843|xuzhou",
        "扬州|32.3916|119.4126|yangzhou",
        "镇江|32.1879|119.4255|zhenjiang",
        "盐城|33.3478|120.1634|yancheng",
        "淮安|33.6100|119.0213|huaian",
        "连云港|34.5966|119.2156|lianyungang",
        "杭州|30.2741|120.1551|hangzhou",
        "宁波|29.8683|121.5440|ningbo",
        "温州|27.9944|120.6994|wenzhou",
        "嘉兴|30.7461|120.7555|jiaxing",
        "绍兴|30.0302|120.5823|shaoxing",
        "台州|28.6564|121.4208|taizhou",
        "金华|29.0792|119.6475|jinhua",
        "黄山|29.7167|118.3378|huangshan",
        "合肥|31.8206|117.2272|hefei",
        "芜湖|31.3529|118.4333|wuhu",
        "蚌埠|32.9167|117.3890|bengbu",
        "福州|26.0745|119.2965|fuzhou",
        "厦门|24.4798|118.0894|xiamen",
        "泉州|24.8741|118.6757|quanzhou",
        "南昌|28.6820|115.8579|nanchang",
        "九江|29.7121|116.0025|jiujiang",
        "赣州|25.8311|114.9352|ganzhou",
        "郑州|34.7466|113.6254|zhengzhou",
        "洛阳|34.6197|112.4540|luoyang",
        "开封|34.7971|114.3103|kaifeng",
        "武汉|30.5928|114.3055|wuhan",
        "宜昌|30.6915|111.2865|yichang",
        "襄阳|32.0091|112.1226|xiangyang",
        "长沙|28.2282|112.9388|changsha",
        "株洲|27.8275|113.1338|zhuzhou",
        "湘潭|27.8290|112.9401|xiangtan",
        "衡阳|26.8899|112.5723|hengyang",
        "岳阳|29.3709|113.1290|yueyang",
        "广州|23.1291|113.2644|guangzhou",
        "深圳|22.5431|114.0579|shenzhen",
        "东莞|23.0207|113.7518|dongguan",
        "佛山|23.0218|113.1214|foshan",
        "中山|22.5170|113.3922|zhongshan",
        "珠海|22.2710|113.5767|zhuhai",
        "惠州|23.1116|114.4246|huizhou",
        "汕头|23.3541|116.6816|shantou",
        "南宁|22.8170|108.3665|nanning",
        "桂林|25.2737|110.2900|guilin",
        "海口|20.0442|110.1999|haikou",
        "三亚|18.2528|109.5119|sanya",
        "香港|22.3193|114.1694|xianggang,hk",
        "澳门|22.1987|113.5439|aomen",
        "台北|25.0330|121.5654|taibei",
        "高雄|22.6273|120.3014|gaoxiong",
        "成都|30.5728|104.0668|chengdu",
        "绵阳|31.4673|104.6807|mianyang",
        "攀枝花|26.5807|101.7184|panzhihua",
        "乐山|29.5537|103.7654|leshan",
        "宜宾|28.7704|104.6423|yibin",
        "泸州|28.8692|105.4433|luzhou",
        "重庆|29.5630|106.5516|chongqing",
        "贵阳|26.6470|106.9270|guiyang",
        "遵义|27.7256|106.9270|zunyi",
        "凯里|26.5836|107.9771|kaili",
        "昆明|25.0389|102.7183|kunming",
        "曲靖|25.5013|103.8008|qujing",
        "玉溪|24.3514|102.5472|yuxi",
        "大理|25.6065|100.2676|dali",
        "丽江|26.8721|100.2327|lijiang",
        "西双版纳|21.9501|100.7970|xishuangbanna",
        "拉萨|29.6520|91.1721|lasa",
        "日喀则|29.2673|88.8817|rikaze",
        "林芝|29.6457|94.3620|linzhi",
        "昌都|31.1770|97.1720|changdu",
        "西安|34.3416|108.9398|xian",
        "榆林|38.2859|109.7347|yulin",
        "延安|36.5850|109.4921|yanan",
        "兰州|36.0611|103.8343|lanzhou",
        "天水|34.5809|105.7264|tianshui",
        "酒泉|39.7311|98.5090|jiuquan",
        "敦煌|40.1421|94.6617|dunhuang",
        "嘉峪关|39.7716|98.2891|jiayuguan",
        "西宁|36.6171|101.7782|xining",
        "银川|38.4872|106.2309|yinchuan",
        "乌鲁木齐|43.8256|87.6168|wulumuqi,urumqi",
        "克拉玛依|45.5952|84.8705|kelamayi",
        "喀什|39.4704|75.9898|kashi,kashgar",
        "伊犁|43.9219|81.3179|yili",
        "阿勒泰|47.8484|88.1396|aletai",
        "张家界|29.1171|110.4793|zhangjiajie",
        "吉林|43.8379|126.5495|jilin",
        "鞍山|41.1086|122.9956|anshan",
        "大庆|46.5905|125.1035|daqing",
        "齐齐哈尔|47.3543|123.9182|qiqihaer",
        "牡丹江|44.5586|129.6307|mudanjiang"
    )

    private data class City(val name: String, val lat: Double, val lon: Double, val aliases: List<String>)

    private val cities: List<City> by lazy {
        RAW.mapNotNull { line ->
            val p = line.split("|")
            if (p.size < 3) return@mapNotNull null
            try {
                City(
                    name = p[0],
                    lat = p[1].toDouble(),
                    lon = p[2].toDouble(),
                    aliases = if (p.size > 3) p[3].split(",").filter { it.isNotBlank() } else emptyList()
                )
            } catch (_: Exception) { null }
        }.distinctBy { it.name }
    }

    /** 离线搜索：名称/别名匹配，精确优先，最多返回 8 条。 */
    fun search(query: String): List<Place> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()

        fun matches(c: City): Boolean =
            c.name.lowercase().contains(q) || c.aliases.any { it.contains(q) }

        fun score(c: City): Int = when {
            c.name.equals(q, true) -> 0
            c.name.lowercase().startsWith(q) -> 1
            c.aliases.any { it.equals(q, true) } -> 2
            else -> 3
        }

        return cities.filter { matches(it) }
            .sortedBy { score(it) }
            .take(8)
            .map { Place(it.name, it.lat, it.lon) }
    }
}
