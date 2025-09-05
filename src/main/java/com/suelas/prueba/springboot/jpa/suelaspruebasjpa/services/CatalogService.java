package com.suelas.prueba.springboot.jpa.suelaspruebasjpa.services;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.suelas.prueba.springboot.jpa.suelaspruebasjpa.models.dto.DetailsDto;
import com.suelas.prueba.springboot.jpa.suelaspruebasjpa.models.entities.Color;
import com.suelas.prueba.springboot.jpa.suelaspruebasjpa.models.entities.Product;
import com.suelas.prueba.springboot.jpa.suelaspruebasjpa.models.entities.Talla;
import com.suelas.prueba.springboot.jpa.suelaspruebasjpa.models.entities.Tamanio;
import com.suelas.prueba.springboot.jpa.suelaspruebasjpa.models.entities.Tipo;
import com.suelas.prueba.springboot.jpa.suelaspruebasjpa.repositories.ColorRepository;
import com.suelas.prueba.springboot.jpa.suelaspruebasjpa.repositories.ProductRespository;
import com.suelas.prueba.springboot.jpa.suelaspruebasjpa.repositories.TallaRepository;
import com.suelas.prueba.springboot.jpa.suelaspruebasjpa.repositories.TamanioRepository;
import com.suelas.prueba.springboot.jpa.suelaspruebasjpa.repositories.TipoRepository;

@Service
public class CatalogService {

    @Autowired
    private TallaRepository tallaRepository;

    @Autowired
    private ColorRepository colorRepository;

    @Autowired
    private TipoRepository tipoRepository;

    @Autowired
    private TamanioRepository tamanioRepository;

    @Autowired
    private ProductRespository productRespository;

    @Transactional(readOnly = true)
    public List<Product> listRebajas(){
        return productRespository.findByRebajaTrue();
    }

    @SuppressWarnings("null")
    @Transactional(readOnly = true)
    public List<Product> listTallaDetail(DetailsDto details) {
        List<Long> ids = new ArrayList<>();
        List<Product> productList = new ArrayList<>();

        //Empeazmos verificando que el atributte dto de talla no este vacio, de no estarlo se comenzara el filtrado
        //verificando si existen otros atributos de busqueda y si estos coinciden con productos en la bd; ya que de 
        //no corresponder a las combinaciones de busqueda se devuelve una lista vacia al controlador que devolvera
        //una respuesta not found al cliente, de lo contrario la lista de prods encontrados correspondientes a los 
        // campos de busqueda enviados. Si aqui se encontro que el atributo talla esta vacio, entonces se brinca al sig
        //filtro condicional donde buscara por el sig atributo ya descartando el atributto talla y asi sucesivamente 
        //hasta cubrir todos los campos y combinaciones de busqueda
        if (!details.getTalla().isBlank()) {
            Talla talla = null;
            //traemos una talla con sus productos asociados
            Optional<Talla> opTalla = tallaRepository.findOneWithProducts(details.getTalla());
            //pregunta si fue encontrado en la bd
            if (opTalla.isPresent()) {
                talla = opTalla.orElseThrow();
            }
            //trae la lista de ids correspondiente a los prods asociados a la talla
            ids = talla.getProducts().stream().map(p -> p.getId()).collect(Collectors.toList());
            //pregunta si la lista no esta vacia para traer la lista completa de productos encontrados de la bd
            //y meterlos en productList
            if (!ids.isEmpty()) {
                productList = productRespository.findProductsByIds(ids);
                //si la lista esta vacia el metodo retorna una lista vacia al controller
            } else { //*AQUI */
                return new ArrayList<>();
            }
            
            //si encontro productos asociados al atributo anterior, ahora se busca por color
            //se asegura que el atributte dto color no venga vacio y de estarlo pasara al sig filtro de atributo
            if (!details.getColor().isBlank()) {
                //aqui se llama al metodo idsListColors que itera la lista de productos productList resultante del
                //primer filtro de busqueda para buscar sus en su lista de colores se encuantra el atributo color del dto
                //y de no estarlo remueve el id de ese producto de la lista de ids resultante del filtro anterior, trayendo
                //asi una lista filtrada de ids actualizada por el filtro
                ids = idsListColors(productList, details.getColor(), ids);
                //si la lista no quedo vacia por la presencia de almenos un producto coincidente con el atributo dto de 
                //busqueda, entonces se busca nuevamente con una consulta a la bd los products correspondientes a la lista de
                //ids filtrados
                if (!ids.isEmpty()) {
                    productList = productRespository.findProductsByIds(ids);
                    //si la lista de ids quedo vacia despues del filtro, retornamos una lista vacia al controlador
                } else {
                    return new ArrayList<>();
                }
            }

            //se repite el mismo proceso del filtro anterior pero con el atributte del tipo
            if (!details.getTipo().isBlank()) {
                ids = idsListTipo(productList, details.getTipo(), ids);
                if (!ids.isEmpty()) {
                    productList = productRespository.findProductsByIds(ids);
                } else {
                    return new ArrayList<>();
                }
            }
            //se repite el mismo proceso del filtro anterior pero con el atributte del tamaño
            if (!details.getTamanio().isBlank()) {
                ids = idsListTamanio(productList, details.getTamanio(), ids);
                if (!ids.isEmpty()) {
                    productList = productRespository.findProductsByIds(ids);
                } else {
                    return new ArrayList<>();
                }
            }
            System.out.println("LISTA DE IDS FILTRADOS------------>" + ids);
            return productList;
        } //se retorna la lista de products resultante del filtro
        //FIN DEL PRIMER FILTRO DE BUSQUEDA--------------------------------------------->

        //si no se encontro valor en el atributo talla del dto, la busqueda comienza aqui ya descartando talla y repite el
        //mismo patron de busqueda y filtrado
        else if (!details.getColor().isBlank()) {
            Color color = null;
            Optional<Color> opColor = colorRepository.findOneWithProducts(details.getColor());
            if (opColor.isPresent()) {
                color = opColor.orElseThrow();
            }
            ids = color.getProducts().stream().map(p -> p.getId()).collect(Collectors.toList());
            if (!ids.isEmpty()) {
                productList = productRespository.findProductsByIds(ids);
                System.out.println("----------------------> " + ids);
            } else {
                return new ArrayList<>();
            }

            if (!details.getTipo().isBlank()) {
                ids = idsListTipo(productList, details.getTipo(), ids);
                if (!ids.isEmpty()) {
                    productList = productRespository.findProductsByIds(ids);
                } else {
                    return new ArrayList<>();
                }
            }

            if (!details.getTamanio().isBlank()) {
                ids = idsListTamanio(productList, details.getTamanio(), ids);
                if (!ids.isEmpty()) {
                    productList = productRespository.findProductsByIds(ids);
                } else {
                    return new ArrayList<>();
                }

            }
            System.out.println("LISTA DE IDS FILTRADOS------------>" + ids);
            return productList;
        }
        //FIN DEL SEGUNDO FILTRO DE BUSQUEDA------------------------------------------->

        else if (!details.getTipo().isBlank()) {
            Tipo tipo = null;
            Optional<Tipo> opTipo = tipoRepository.findOneWithProducts(details.getTipo());
            if (opTipo.isPresent()) {
                tipo = opTipo.orElseThrow();
            }
            ids = tipo.getProducts().stream().map(p -> p.getId()).collect(Collectors.toList());
            if (!ids.isEmpty()) {
                productList = productRespository.findProductsByIds(ids);
            } else {
                return new ArrayList<>();
            }

            if (!details.getTamanio().isBlank()) {
                ids = idsListTamanio(productList, details.getTamanio(), ids);
                if (!ids.isEmpty()) {
                    productList = productRespository.findProductsByIds(ids);
                } else {
                    return new ArrayList<>();
                }
            }
            System.out.println("LISTA DE IDS FILTRADOS------------>" + ids);
            return productList;
        }
        //FIN DEL TERCER FILTRO DE BUSQUEDA----------------------------------------------->
        
        else if (!details.getTamanio().isBlank()) {
            Tamanio tamanio = null;
            Optional<Tamanio> opTamanio = tamanioRepository.findOneWithProducts(details.getTamanio());
            if (opTamanio.isPresent()) {
                tamanio = opTamanio.orElseThrow();
            }
            ids = tamanio.getProducts().stream().map(p -> p.getId()).collect(Collectors.toList());
            if (!ids.isEmpty()) {
                productList = productRespository.findProductsByIds(ids);
            } else {
                return new ArrayList<>();
            }

            System.out.println("LISTA DE IDS FILTRADOS------------>" + ids);
            return productList;
        }
        //FIN DEL CUARTO FILTRO DE BUSQUEDA------------------------------------------------>
        return new ArrayList<>();
    }
    //FIN DEL METODO DE BUSQUEDA POR FILTRADO----------------------------------------------------->

    public List<Long> idsListTipo(List<Product> productList, String detail, List<Long> ids) {

        for (Product product : productList) {
            if (!product.getTipo().getName().equals(detail)) {
                ids.remove(product.getId());
            }
        }
        return ids;
    }

    public List<Long> idsListTamanio(List<Product> productList, String detail, List<Long> ids) {

        for (Product product : productList) {
            if (!product.getTamanio().getName().equals(detail)) {
                ids.remove(product.getId());
            }
        }
        return ids;
    }

    public List<Long> idsListColors(List<Product> productList, String detail, List<Long> ids) {
        for (Product product : productList) {
            if (!product.getColor().getName().equals(detail)) {
                ids.remove(product.getId());
            }
        }
        return ids;
    }

    public List<Long> idsListTallas(List<Product> productList, String details, List<Long> ids) {
        for (Product product : productList) {
            boolean flag = false;
            for (Talla talla : product.getTallas()) {
                if (talla.getName().contains(details)) {
                    flag = true;
                }
            }
            if (flag == false) {
                ids.remove(product.getId());
            }
        }
        return ids;
    }

}
