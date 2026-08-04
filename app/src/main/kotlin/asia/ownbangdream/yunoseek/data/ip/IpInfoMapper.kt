package asia.ownbangdream.yunoseek.data.ip

import asia.ownbangdream.yunoseek.data.remote.dto.IpInfoDto

object IpInfoMapper {

    private val regionMap = mapOf(
        "Beijing" to "北京",
        "Shanghai" to "上海",
        "Tianjin" to "天津",
        "Chongqing" to "重庆",
        "Guangdong" to "广东",
        "Jiangsu" to "江苏",
        "Zhejiang" to "浙江",
        "Shandong" to "山东",
        "Henan" to "河南",
        "Hebei" to "河北",
        "Hunan" to "湖南",
        "Hubei" to "湖北",
        "Sichuan" to "四川",
        "Fujian" to "福建",
        "Anhui" to "安徽",
        "Jiangxi" to "江西",
        "Shanxi" to "山西",
        "Shaanxi" to "陕西",
        "Gansu" to "甘肃",
        "Qinghai" to "青海",
        "Yunnan" to "云南",
        "Guizhou" to "贵州",
        "Hainan" to "海南",
        "Liaoning" to "辽宁",
        "Jilin" to "吉林",
        "Heilongjiang" to "黑龙江",
        "Guangxi" to "广西",
        "Inner Mongolia" to "内蒙古",
        "Nei Mongol" to "内蒙古",
        "Tibet" to "西藏",
        "Xizang" to "西藏",
        "Ningxia" to "宁夏",
        "Xinjiang" to "新疆"
    )

    private val cityMap = mapOf(
        "Dongguan" to "东莞",
        "Shenzhen" to "深圳",
        "Guangzhou" to "广州",
        "Foshan" to "佛山",
        "Zhuhai" to "珠海",
        "Zhongshan" to "中山",
        "Huizhou" to "惠州",
        "Jiangmen" to "江门",
        "Shantou" to "汕头",
        "Zhanjiang" to "湛江",
        "Zhaoqing" to "肇庆",
        "Maoming" to "茂名",
        "Nanjing" to "南京",
        "Suzhou" to "苏州",
        "Wuxi" to "无锡",
        "Changzhou" to "常州",
        "Nantong" to "南通",
        "Xuzhou" to "徐州",
        "Yangzhou" to "扬州",
        "Yancheng" to "盐城",
        "Hangzhou" to "杭州",
        "Ningbo" to "宁波",
        "Wenzhou" to "温州",
        "Shaoxing" to "绍兴",
        "Jiaxing" to "嘉兴",
        "Jinhua" to "金华",
        "Taizhou" to "台州",
        "Jinan" to "济南",
        "Qingdao" to "青岛",
        "Yantai" to "烟台",
        "Weifang" to "潍坊",
        "Zhengzhou" to "郑州",
        "Luoyang" to "洛阳",
        "Shijiazhuang" to "石家庄",
        "Tangshan" to "唐山",
        "Baoding" to "保定",
        "Wuhan" to "武汉",
        "Changsha" to "长沙",
        "Chengdu" to "成都",
        "Xi'an" to "西安",
        "Xian" to "西安",
        "Hefei" to "合肥",
        "Fuzhou" to "福州",
        "Xiamen" to "厦门",
        "Nanchang" to "南昌",
        "Shenyang" to "沈阳",
        "Dalian" to "大连",
        "Harbin" to "哈尔滨",
        "Changchun" to "长春",
        "Kunming" to "昆明",
        "Guiyang" to "贵阳",
        "Nanning" to "南宁",
        "Haikou" to "海口",
        "Sanya" to "三亚",
        "Lhasa" to "拉萨",
        "Urumqi" to "乌鲁木齐",
        "Yinchuan" to "银川",
        "Xining" to "西宁",
        "Taiyuan" to "太原",
        "Hohhot" to "呼和浩特",
        "Huhehaote" to "呼和浩特",
        "Wuhu" to "芜湖",
        "Bengbu" to "蚌埠",
        "Zhangzhou" to "漳州",
        "Putian" to "莆田",
        "Quanzhou" to "泉州",
        "Jiujiang" to "九江",
        "Ganzhou" to "赣州",
        "Zibo" to "淄博",
        "Linyi" to "临沂",
        "Kaifeng" to "开封",
        "Xinxiang" to "新乡",
        "Qinhuangdao" to "秦皇岛",
        "Handan" to "邯郸",
        "Yichang" to "宜昌",
        "Xiangyang" to "襄阳",
        "Mianyang" to "绵阳",
        "Deyang" to "德阳",
        "Baoji" to "宝鸡",
        "Weinan" to "渭南",
        "Datong" to "大同",
        "Yangquan" to "阳泉",
        "Baotou" to "包头",
        "Erdos" to "鄂尔多斯",
        "Guilin" to "桂林",
        "Liuzhou" to "柳州",
        "Zunyi" to "遵义",
        "Dali" to "大理",
        "Tianshui" to "天水"
    )

    private val ispMap = linkedMapOf(
        "China Mobile" to "中国移动",
        "CMCC" to "中国移动",
        "China Telecom" to "中国电信",
        "CHINANET" to "中国电信",
        "Chinanet" to "中国电信",
        "China Unicom" to "中国联通",
        "CHINA169" to "中国联通",
        "CUINET" to "中国联通",
        "China Tietong" to "中国铁通",
        "CERNET" to "中国教育和科研计算机网",
        "China Education and Research Network" to "中国教育和科研计算机网",
        "CNNIC" to "中国互联网络信息中心",
        "Alibaba" to "阿里巴巴",
        "Aliyun" to "阿里云",
        "Tencent Cloud" to "腾讯云",
        "Tencent" to "腾讯",
        "Huawei Cloud" to "华为云",
        "Baidu" to "百度",
        "ByteDance" to "字节跳动",
        "JD Cloud" to "京东云",
        "UCloud" to "UCloud",
        "China Science and Technology Network" to "中国科技网",
        "CSTNET" to "中国科技网"
    )

    fun map(dto: IpInfoDto): IpAttribution {
        val country = dto.country.clean()
        val isHongKong = country.equals("Hong Kong", ignoreCase = true)
        val isMacau = country.equals("Macau", ignoreCase = true) ||
            country.equals("Macao", ignoreCase = true)
        val isTaiwan = country.equals("Taiwan", ignoreCase = true)
        val isChina = country.equals("China", ignoreCase = true)

        val location = when {
            isHongKong -> "中国香港"
            isMacau -> "中国澳门"
            isTaiwan -> "中国台湾"
            isChina -> buildChinaLocation(dto)
            else -> buildForeignLocation(dto)
        }

        return IpAttribution(
            ip = dto.ip.clean(),
            location = location,
            country = dto.country.cleanOrNull(),
            organization = dto.organization.cleanOrNull(),
            isMainlandChina = isChina
        )
    }

    private fun buildChinaLocation(dto: IpInfoDto): String {
        val region = localize(regionMap, dto.region)
        val city = localize(cityMap, dto.city)
        val place = listOfNotNull(region, city)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(" ")
            .ifBlank { "中国大陆" }
        return appendOrganization(place, dto.organization)
    }

    private fun buildForeignLocation(dto: IpInfoDto): String {
        val place = listOfNotNull(dto.country.cleanOrNull(), dto.region.cleanOrNull(), dto.city.cleanOrNull())
            .joinToString(" ")
            .ifBlank { "未知地区" }
        return appendOrganization(place, dto.organization)
    }

    private fun localize(map: Map<String, String>, value: String?): String? {
        val clean = value.cleanOrNull() ?: return null
        return map.entries.firstOrNull { it.key.equals(clean, ignoreCase = true) }?.value ?: clean
    }

    private fun appendOrganization(place: String, organization: String?): String {
        val cleanOrganization = organization.cleanOrNull() ?: return place
        val localized = ispMap.entries.firstOrNull {
            cleanOrganization.contains(it.key, ignoreCase = true)
        }?.value ?: cleanOrganization
        return "$place · $localized"
    }

    private fun String?.clean(): String = this?.trim().orEmpty()

    private fun String?.cleanOrNull(): String? = clean().takeIf { it.isNotEmpty() }
}
