package com.referral.rag;
public final class RagSource {
    private final String id,title,organization,url;
    public RagSource(String id,String title,String organization,String url){this.id=id;this.title=title;this.organization=organization;this.url=url;}
    public String getId(){return id;} public String getTitle(){return title;} public String getOrganization(){return organization;} public String getUrl(){return url;}
}
