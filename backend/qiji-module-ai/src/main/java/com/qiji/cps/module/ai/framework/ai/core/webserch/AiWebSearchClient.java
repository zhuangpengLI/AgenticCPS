package com.qiji.cps.module.ai.framework.ai.core.webserch;

/**
 * 网络搜索客户端接口
 *
 * @author AgenticCPS源码
 */
public interface AiWebSearchClient {

    /**
     * 网页搜索
     *
     * @param request 搜索请求
     * @return 搜索结果
     */
    AiWebSearchResponse search(AiWebSearchRequest request);

    /**
     * 读取网页正文
     *
     * @param url 网页地址
     * @return 网页内容
     */
    AiWebFetchResponse fetch(String url);

}
