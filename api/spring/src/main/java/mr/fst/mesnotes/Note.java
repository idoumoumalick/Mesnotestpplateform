package mr.fst.mesnotes;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.ManyToOne;



@Entity
public class Note {

    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long etudiantId;

    @Column  (nullable = false)
    private double valeur;

    @Column ( length = 500)
    private String commentaire;

    @ManyToOne(optional = false)
    @JoinColumn(nullable = false)
    private Matiere matiere;

    protected Note(){
        
    }
    protected Note(Long etudiantId, double valeur,  Matiere matiere,String commentaire) {
        this.etudiantId = etudiantId;
        this.valeur = valeur;   
        this.commentaire = commentaire;
        this.matiere = matiere;
    }

    public Long getId() { return id; }
    public Long getEtudiantId() { return etudiantId; }
    public double getValeur() { return valeur; }
    public String getCommentaire() { return commentaire; }
    public Matiere getMatiere() { return matiere; }
    

    public void setValeur(double valeur) { 
        this.valeur = valeur; 
        }

}



    
