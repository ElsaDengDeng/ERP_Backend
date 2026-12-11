package com.erp.online.security;

import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import com.erp.online.purchaseorder.application.dto.PurchaseOrderListResponse;
import com.erp.online.purchaseorder.domain.PurchaseOrderStatus;

@Service
public class PurchaseOrderAuthorization {
    private final NamedParameterJdbcTemplate jdbc;
    private final AuthorizationService authorization;
    public PurchaseOrderAuthorization(NamedParameterJdbcTemplate jdbc,AuthorizationService authorization) {
        this.jdbc=jdbc; this.authorization=authorization;
    }

    public void require(long id,String action,boolean lock) {
        // 会社/部門/所有者はリクエストから受け取らず、対象伝票から取得する。
        var targets=jdbc.query("SELECT Company_ID,Department_ID,OwnerUser_ID FROM dbo.E_PurchaseOrder "
                +(lock ? "WITH (UPDLOCK,HOLDLOCK) " : "")+"WHERE PurchaseOrder_ID=:id",
                Map.of("id",id),(rs,n)->new AuthorizationService.DataTarget(rs.getObject("Company_ID",Long.class),
                rs.getObject("Department_ID",Long.class),rs.getObject("OwnerUser_ID",Long.class)));
        if(targets.size()!=1) throw new AccessDeniedException("対象データを操作する権限がありません。");
        if (!authorization.legacyAllowed("purchase_order",action)) authorization.requireData("purchase_order",action,targets.getFirst());
    }

    public void assignCreated(long id,Long companyId,Long departmentId) {
        jdbc.update("UPDATE dbo.E_PurchaseOrder SET Company_ID=:company,Department_ID=:department,OwnerUser_ID=:owner WHERE PurchaseOrder_ID=:id",
                new MapSqlParameterSource("id",id).addValue("company",companyId).addValue("department",departmentId)
                    .addValue("owner",authorization.currentUser().userId()));
    }

    // EXISTSで割当の重複による二重表示/二重集計を防ぐ。COUNTと取得で同じ条件を使用する。
    private static final String FILTER="""
        FROM dbo.E_PurchaseOrder po
        WHERE EXISTS (SELECT 1 FROM dbo.M_Company c WHERE c.Company_ID=po.Company_ID AND c.Active=1)
          AND (po.Department_ID IS NULL OR EXISTS (SELECT 1 FROM dbo.M_Department d
               WHERE d.Company_ID=po.Company_ID AND d.Department_ID=po.Department_ID AND d.Active=1))
          AND EXISTS (SELECT 1 FROM dbo.V_AuthorizationGrant g
              WHERE g.AppUser_ID=:actor AND g.ResourceCode='purchase_order' AND g.ActionCode='read' AND g.ScopeKind='DATA'
                AND g.ValidFrom<=:now AND (g.ValidTo IS NULL OR :now<g.ValidTo)
                AND (g.ScopeType='ALL_COMPANIES'
                  OR (g.ScopeType='COMPANY' AND g.Company_ID=po.Company_ID)
                  OR (g.ScopeType='DEPARTMENT' AND g.Company_ID=po.Company_ID AND g.Department_ID=po.Department_ID)
                  OR (g.ScopeType='OWN' AND g.Company_ID=po.Company_ID AND po.OwnerUser_ID=:actor)))
        """;
    private static final Map<String,String> SORT=Map.of(
        "id","po.PurchaseOrder_ID","purchaseOrderId","po.PurchaseOrder_ID",
        "purchaseOrderNo","po.PurchaseOrder_No","orderDate","po.PurchaseOrder_Date",
        "status","po.PurchaseOrder_StatusCode");

    public Page<PurchaseOrderListResponse> findAll(Pageable pageable) {
        if(pageable.isUnpaged() || pageable.getPageSize()>100 || pageable.getOffset()>Integer.MAX_VALUE)
            throw new IllegalArgumentException("ページサイズは1～100、オフセットは整数範囲で指定してください。");
        var order=new java.util.ArrayList<String>();
        for(var s:pageable.getSort()) {
            if(!SORT.containsKey(s.getProperty()) || s.isIgnoreCase()
                    || s.getNullHandling()!=org.springframework.data.domain.Sort.NullHandling.NATIVE)
                throw new IllegalArgumentException("未対応の並び替え指定です。");
            order.add(SORT.get(s.getProperty())+(s.isAscending()?" ASC":" DESC"));
        }
        order.add("po.PurchaseOrder_ID ASC");
        var params=new MapSqlParameterSource("actor",authorization.currentUser().userId())
            .addValue("now",authorization.now()).addValue("offset",pageable.getOffset()).addValue("size",pageable.getPageSize());
        String filter=authorization.legacyAllowed("purchase_order","read") ? " FROM dbo.E_PurchaseOrder po " : FILTER;
        Long total=jdbc.queryForObject("SELECT COUNT_BIG(po.PurchaseOrder_ID) "+filter,params,Long.class);
        String sql="""
            SELECT po.PurchaseOrder_ID,po.PurchaseOrder_No,po.Project_ID,
                (SELECT p.Project_Name FROM dbo.M_Project p WHERE p.Project_ID=po.Project_ID) AS ProjectName,
                po.Supplier_ID,(SELECT s.Supplier_Name FROM dbo.M_Supplier s WHERE s.Supplier_ID=po.Supplier_ID) AS SupplierName,
                po.PurchaseOrder_Date,po.PurchaseOrder_CurrencyCode,po.PurchaseOrder_StatusCode,
                (SELECT MIN(d.PurchaseOrderDetail_RequestedDeliveryDate) FROM dbo.E_PurchaseOrderDetail d
                 WHERE d.PurchaseOrder_ID=po.PurchaseOrder_ID) AS RequestedDeliveryDate
            """+filter+" ORDER BY "+String.join(",",order)+" OFFSET :offset ROWS FETCH NEXT :size ROWS ONLY";
        List<PurchaseOrderListResponse> content=jdbc.query(sql,params,(rs,n)->new PurchaseOrderListResponse(
            rs.getLong("PurchaseOrder_ID"),rs.getString("PurchaseOrder_No"),rs.getLong("Project_ID"),rs.getString("ProjectName"),
            rs.getLong("Supplier_ID"),rs.getString("SupplierName"),rs.getObject("PurchaseOrder_Date",java.time.LocalDate.class),
            rs.getString("PurchaseOrder_CurrencyCode"),PurchaseOrderStatus.fromDatabaseValue(rs.getString("PurchaseOrder_StatusCode")).name(),
            rs.getObject("RequestedDeliveryDate",java.time.LocalDate.class)));
        return new PageImpl<>(content,pageable,total==null?0:total);
    }
}
