<?xml version="1.0" encoding="UTF-8"?>
<xsl:stylesheet version="2.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform" xmlns:xs="http://www.w3.org/2001/XMLSchema" xmlns:fn="http://www.w3.org/2005/xpath-functions">
	<xsl:output method="text" version="1.0" encoding="UTF-8" indent="yes"/>
	
  <xsl:decimal-format name="euro" decimal-separator=',' grouping-separator='.' />	
  <xsl:decimal-format name="us" decimal-separator='.' grouping-separator=',' />	  
	
	<xsl:template match="*">
		<xsl:value-of select="Documents/Document/Fields/INVDATE"/>
		<xsl:text>;</xsl:text>
		<xsl:value-of select="Documents/Document/File"/>
		<xsl:text>;</xsl:text>
		<xsl:value-of select="Documents/Document/Fields/VENDNO"/>
		<xsl:text>;</xsl:text>
		<xsl:value-of select="Documents/Document/Fields/InvoiceType"/>
		<xsl:text>;</xsl:text>
		<xsl:value-of select="Documents/Document/Fields/INVNO"/>
		<xsl:text>;</xsl:text>
		<xsl:value-of select="Documents/Document/Fields/INVDATE"/>
		<xsl:text>;</xsl:text>
		<xsl:text>;</xsl:text>
		<xsl:text>;</xsl:text>
		<xsl:text>;</xsl:text>
		<xsl:text>;</xsl:text>
		<xsl:value-of select="format-number(concat(substring-before(Documents/Document/Fields/Total,','),'.',substring-after(Documents/Document/Fields/Total,',')),'#.00;#.00'), ',' , '.')"/>
		<xsl:text>;</xsl:text>
		<xsl:text>;</xsl:text>
		<xsl:value-of select="Documents/Document/Fields/CompanyID"/>
		<xsl:text>;</xsl:text>
	</xsl:template>
</xsl:stylesheet>
